package com.ipvio.stream

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.lang.reflect.Proxy
import java.net.InetAddress
import java.net.ServerSocket
import java.nio.file.Files
import java.util.Locale
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executor
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread

/**
 * T-587: the requests of [MetaRepo] and [CreditsRepo], run for real against a small local server. TMDB and OMDb are entered as
 * the main servers of two playlists whose backup is the local server and answered last, so nothing leaves the computer.
 */
class MetaRepoRequestsTest {
    private class Answer(val code: Int, val body: String)

    /** [route] gives the answer for a path; null = the request is accepted and never answered. */
    private class Server(val route: (String) -> Answer?) {
        private val socket = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
        val base = "http://127.0.0.1:${socket.localPort}"
        val paths = CopyOnWriteArrayList<String>()
        /** Counted down when a request without an answer arrived, and when the client hung up on it. */
        val waiting = CountDownLatch(1)
        val hungUp = CountDownLatch(1)

        init {
            thread(isDaemon = true) {
                while (!socket.isClosed) {
                    val s = runCatching { socket.accept() }.getOrNull() ?: break
                    thread(isDaemon = true) { runCatching { s.use {
                        val r = it.getInputStream().bufferedReader()
                        val head = generateSequence { r.readLine()?.takeIf { l -> l.isNotEmpty() } }.toList()
                        if (head.isEmpty()) return@use
                        val path = head[0].split(' ')[1]
                        paths.add(path)
                        val a = route(path)
                        if (a == null) { waiting.countDown(); runCatching { r.read() }; hungUp.countDown(); return@use }
                        val b = a.body.toByteArray()
                        it.getOutputStream().apply {
                            write("HTTP/1.1 ${a.code} X\r\nContent-Length: ${b.size}\r\nConnection: close\r\n\r\n".toByteArray()); write(b); flush()
                        }
                    } } }
                }
            }
        }

        fun count(part: String) = paths.count { part in it }
        fun stop() = socket.close()
    }

    private class Ctx(val dir: File) : ContextWrapper(null) {
        private val editor: SharedPreferences.Editor = proxy { null }
        private val prefs: SharedPreferences = proxy { editor }
        override fun getApplicationContext(): Context = this
        override fun getFilesDir(): File = dir
        override fun getSharedPreferences(name: String, mode: Int) = prefs

        /** Answers a call with itself (editor), [other] or nothing. */
        private inline fun <reified T> proxy(crossinline other: () -> Any?): T =
            Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { self, m, _ ->
                when { m.returnType == Void.TYPE -> null; m.name == "commit" -> true; m.returnType.isInstance(self) -> self; else -> other() }
            } as T
    }

    private val dir = Files.createTempDirectory("meta").toFile()
    private val ctx = Ctx(dir)
    private var server: Server? = null

    private fun serve(route: (String) -> Answer?): Server {
        val s = Server(route).also { server = it }
        HostFailover.setGroups(listOf(
            listOf("https://api.themoviedb.org/3", s.base + "/3"), listOf("https://www.omdbapi.com", s.base + "/omdb")))
        HostFailover.markWorking(s.base + "/3/x"); HostFailover.markWorking(s.base + "/omdb/x")
        return s
    }

    private fun field(name: String) = MetaRepo.javaClass.getDeclaredField(name).apply { isAccessible = true }
    private fun clear(name: String) { when (val f = field(name).get(null)) { is MutableMap<*, *> -> f.clear(); is MutableSet<*> -> f.clear(); else -> error(name) } }

    /** A fresh start of the app: only the files count. */
    private fun restart() {
        MetaRepo.trim()
        for (f in listOf("mem", "slim", "misses", "slimTs", "missTs")) clear(f)
        (field("indexLoaded").get(null) as java.util.concurrent.atomic.AtomicBoolean).set(false)
        field("indexIncomplete").setBoolean(null, false)
        field("dirty").setBoolean(null, false)
    }

    private val locale = Locale.getDefault()

    @Before fun before() { Locale.setDefault(Locale.FRANCE); restart(); Config.save(ctx, "tmdbkey", "omdbkey" + System.nanoTime()) }

    @After fun after() {
        server?.stop()
        Locale.setDefault(locale)
        HostFailover.setGroups(emptyList())
        Config.save(ctx, "", "")
        restart()
        dir.deleteRecursively()
    }

    /** A title of its own for each test: some notes ("asked once per app start") are kept in the objects. */
    private fun movie(name: String, url: String = "http://p/x") = Item("$name-id", Kind.MOVIE, name, null, url, null, "g")

    private fun ok(body: String) = Answer(200, body)
    private fun hit(name: String, id: Int = 7) = ok("""{"results":[{"id":$id,"title":"$name","vote_count":5}]}""")
    private fun details(name: String, imdb: String, cert: String? = null, overview: String = "text") = ok(
        """{"title":"$name","overview":"$overview","imdb_id":"$imdb","genres":[{"id":1,"name":"Drama"}],"production_countries":[{"iso_3166_1":"FR"}]""" +
            (if (cert == null) "" else ""","release_dates":{"results":[{"iso_3166_1":"US","release_dates":[{"type":3,"certification":"$cert"}]}]}""") + "}")
    private val rated = ok("""{"Response":"True","imdbRating":"7.5","Rated":"R","Ratings":[{"Source":"Rotten Tomatoes","Value":"81%"}]}""")

    /** Every step on the thread of the caller, a screen: start, stored file, result. Before, it also got each answer to read. */
    @Test
    fun theScreenIsNotAskedToReadTheAnswers() {
        serve { p -> when { "/search/" in p -> hit("Iota"); p.startsWith("/omdb") -> rated; "/season/" in p -> ok("""{"episodes":[{"episode_number":1,"name":"One"}]}""")
            else -> details("Iota", "tt0000009") } }
        val steps = AtomicInteger()
        val screen = Executor { r -> steps.incrementAndGet(); SCREEN.execute(r) }.asCoroutineDispatcher()
        fun <T> steps(block: suspend () -> T): Int { steps.set(0); runBlocking { withContext(screen) { assertNotNull(block()) } }; return steps.get() }
        steps { MetaRepo.cached(movie("Iota")) ?: "loaded" }
        val found = steps { MetaRepo.basic(ctx, movie("Iota")) }
        assertTrue("search: $found", found <= 3)
        val detail = steps { MetaRepo.extended(ctx, movie("Iota"), needAge = true) }
        assertTrue("details: $detail", detail <= 2)
        val season = steps { MetaRepo.season(990003, 1, "tt0000009").single() }
        assertTrue("season: $season", season <= 2)
        assertEquals("from memory", 1, steps { MetaRepo.extended(ctx, movie("Iota"), needAge = true) })
    }

    @Test
    fun openingABrowsedTitleAsksOmdbOnlyOnce() = runBlocking {
        val s = serve { p -> when { "/search/" in p -> hit("Alpha"); p.startsWith("/omdb") -> rated
            else -> details("Alpha", "tt0000001", if ("release_dates" in p) "PG-13" else null) } }
        val i = movie("Alpha")
        val browsed = MetaRepo.extended(ctx, i)!!
        assertEquals("7.5", browsed.imdbRating); assertNull(browsed.age)
        val opened = MetaRepo.extended(ctx, i, needAge = true)!!
        assertEquals(browsed.copy(age = opened.age, ageChecked = true), opened)
        assertTrue(opened.age!!.startsWith("PG-13"))
        assertEquals(1, s.count("/omdb"))
    }

    @Test
    fun omdbIsStillAskedForAnAgeRatingTmdbDoesNotHave() = runBlocking {
        val s = serve { p -> when { "/search/" in p -> hit("Beta"); p.startsWith("/omdb") -> rated; else -> details("Beta", "tt0000002") } }
        val i = movie("Beta")
        MetaRepo.extended(ctx, i)
        assertTrue(MetaRepo.extended(ctx, i, needAge = true)!!.age!!.startsWith("R"))
        assertEquals(2, s.count("/omdb"))
    }

    @Test
    fun aReachedLimitStopsTheNextRequestsButNotThoseWithAnotherKey() = runBlocking {
        var n = 0
        val s = serve { p -> when { "/search/" in p -> hit("Gamma", ++n); p.startsWith("/omdb") -> Answer(429, "{}"); else -> details("Gamma", "tt000001$n") } }
        for (x in 1..3) assertNotNull(MetaRepo.extended(ctx, movie("Gamma $x")))
        assertEquals(1, s.count("/omdb"))
        Config.save(ctx, "tmdbkey", "another")
        MetaRepo.extended(ctx, movie("Gamma 4"))
        assertEquals(2, s.count("/omdb"))
    }

    @Test
    fun leavingATitleEndsItsRequestAndStoresNothing() = runBlocking {
        val s = serve { null }
        val i = movie("Delta")
        val failures = MetaRepo.transientFailures.get()
        val job = async(Dispatchers.Default) { MetaRepo.extended(ctx, i) }
        assertTrue(s.waiting.await(10, TimeUnit.SECONDS))
        withTimeout(3_000) { job.cancelAndJoin() }
        assertTrue("connection closed", s.hungUp.await(3, TimeUnit.SECONDS))
        assertFalse(MetaRepo.missed(i)); assertNull(MetaRepo.cached(i))
        assertEquals("not counted as a failure of TMDB", failures, MetaRepo.transientFailures.get())
        s.stop()
        serve { p -> if ("/search/" in p) hit("Delta") else details("Delta", "tt0000004") }
        assertEquals("tt0000004", MetaRepo.extended(ctx, i)!!.imdbId)
    }

    /** No text in the app's language: the request for the other texts is the one that is cut off. */
    @Test
    fun aTitleLeftHalfWayIsNotStoredAsComplete() = runBlocking {
        Config.save(ctx, "tmdbkey", "")
        val s = serve { p -> when { "/search/" in p -> hit("Epsilon"); "append_to_response" in p -> details("Epsilon", "tt0000005", overview = ""); else -> null } }
        val i = movie("Epsilon")
        val job = async(Dispatchers.Default) { MetaRepo.extended(ctx, i) }
        assertTrue(s.waiting.await(10, TimeUnit.SECONDS))
        withTimeout(3_000) { job.cancelAndJoin() }
        assertFalse(MetaRepo.cached(i)!!.extended)
    }

    @Test
    fun leavingAPageIsNoErrorOfTheCast() = runBlocking {
        val s = serve { null }
        CreditsRepo.lastError = null
        val m = Meta(990001, false, null, null, null, null, null)
        val job = async(Dispatchers.Default) { CreditsRepo.credits(ctx, m) }
        assertTrue(s.waiting.await(10, TimeUnit.SECONDS))
        withTimeout(3_000) { job.cancelAndJoin() }
        assertTrue("connection closed", s.hungUp.await(3, TimeUnit.SECONDS))
        assertNull(CreditsRepo.lastError)
    }

    @Test
    fun theEnglishBiographyComesWithoutTheFilmography() = runBlocking {
        val s = serve { p ->
            if ("language=en-US" in p) ok("""{"name":"Ada","biography":"English text"}""")
            else ok("""{"name":"Ada","biography":"","combined_credits":{"cast":[{"id":3,"media_type":"movie","title":"Film","popularity":1}]}}""")
        }
        val p = CreditsRepo.person(990002)!!
        assertEquals("English text", p.bio)
        assertEquals(listOf("Film"), p.titles.map { it.title })
        assertEquals(1, s.count("combined_credits"))
        assertEquals(2, s.paths.size)
    }

    @Test
    fun anIndexThatCannotBeReadIsNotReplaced() = runBlocking {
        val idx = File(dir, "meta3/_slim.idx")
        serve { hit("Zeta") }
        MetaRepo.loadIndex(ctx)
        MetaRepo.basic(ctx, movie("Zeta"))
        MetaRepo.saveIndex(ctx)
        assertTrue(idx.isFile)
        val whole = idx.readText()
        assertTrue(whole.startsWith("MOVIE|zeta|0\t"))
        restart()
        MetaRepo.loadIndex(ctx)
        assertEquals(7, MetaRepo.cached(movie("Zeta"))?.tmdbId)

        // A read error: a folder in place of the file gives an IOException on opening it
        restart()
        idx.delete(); idx.mkdir()
        MetaRepo.loadIndex(ctx)
        assertTrue(MetaRepo.indexReady)
        MetaRepo.basic(ctx, movie("Eta"))
        MetaRepo.saveIndex(ctx)
        assertTrue("replaced by an index with one title", idx.isDirectory)
    }

    /** Info of the provider without a TMDB key: sorting and the lists need the ratings of every title that was looked at. */
    @Test
    fun providerRatingsStayKnownWhenTheirTextsLeaveTheMemory() = runBlocking {
        Config.save(ctx, "", "")
        val all = (1..450).map { movie("Theta $it", "http://p/movie/u/p/$it.mkv") }
        File(dir, "meta3").mkdirs()
        for (i in all) File(dir, "meta3/" + ("P|" + i.mk).hashCode()).writeText(
            """{"ts":1,"tmdbId":0,"isTv":false,"rating":6.5,"overview":"long text","ext":true,"chk":true}""")
        for (i in all) assertEquals("long text", MetaRepo.providerMeta(ctx, i)?.overview)
        assertTrue(all.all { MetaRepo.cached(it)?.rating == 6.5 })
        assertEquals("texts in memory", 400, all.count { MetaRepo.cached(it)?.overview != null })
        MetaRepo.trim()
        assertTrue(all.all { MetaRepo.cached(it)?.rating == 6.5 })
        assertTrue(all.all { MetaRepo.cached(it)?.overview == null })
        assertTrue(MetaRepo.knownKeys().containsAll(all.map { it.mk }))
        assertEquals("long text", MetaRepo.providerMeta(ctx, all[0])?.overview)
    }

    private companion object {
        val SCREEN: Executor = Executors.newSingleThreadExecutor { r -> Thread(r, "screen").apply { isDaemon = true } }
    }
}
