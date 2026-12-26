package com.ipvio.stream

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.net.InetAddress
import java.net.ServerSocket
import java.nio.file.Files
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/** T-580: the real [PlaylistStore] with stored values in memory and a small local provider. */
class PlaylistStoreWorkTest {
    /** Requests as "path | User-Agent". [route] gives status and body; null = the request is never answered. */
    private class Server(val route: (String, String) -> Pair<Int, String>?) {
        private val socket = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
        val base = "http://127.0.0.1:${socket.localPort}"
        val seen = CopyOnWriteArrayList<Pair<String, String>>()
        val waiting = CountDownLatch(1)

        init {
            thread(isDaemon = true) {
                while (!socket.isClosed) {
                    val s = runCatching { socket.accept() }.getOrNull() ?: break
                    thread(isDaemon = true) { runCatching { s.use {
                        val r = it.getInputStream().bufferedReader()
                        val head = generateSequence { r.readLine()?.takeIf { l -> l.isNotEmpty() } }.toList()
                        if (head.isEmpty()) return@use
                        val path = head[0].split(' ')[1]
                        val ua = head.firstOrNull { h -> h.startsWith("User-Agent:", true) }?.substringAfter(':')?.trim().orEmpty()
                        seen.add(path to ua)
                        val a = route(path, ua)
                        if (a == null) { waiting.countDown(); r.read(); return@use }
                        val b = a.second.toByteArray()
                        it.getOutputStream().apply {
                            write("HTTP/1.1 ${a.first} X\r\nContent-Length: ${b.size}\r\nConnection: close\r\n\r\n".toByteArray()); write(b); flush()
                        }
                    } } }
                }
            }
        }

        fun stop() = socket.close()
    }

    /** Stored values in memory; notes the thread of every commit() that carries the playlists. */
    private class Prefs : SharedPreferences {
        val map = ConcurrentHashMap<String, Any>()
        val listCommits = CopyOnWriteArrayList<Thread>()
        override fun getAll(): MutableMap<String, *> = HashMap(map)
        override fun getString(k: String, d: String?) = map[k] as? String ?: d
        @Suppress("UNCHECKED_CAST") override fun getStringSet(k: String, d: MutableSet<String>?) = map[k] as? MutableSet<String> ?: d
        override fun getInt(k: String, d: Int) = map[k] as? Int ?: d
        override fun getLong(k: String, d: Long) = map[k] as? Long ?: d
        override fun getFloat(k: String, d: Float) = map[k] as? Float ?: d
        override fun getBoolean(k: String, d: Boolean) = map[k] as? Boolean ?: d
        override fun contains(k: String) = map.containsKey(k)
        override fun registerOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
        override fun unregisterOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
        override fun edit() = object : SharedPreferences.Editor {
            private val put = LinkedHashMap<String, Any?>()
            private fun set(k: String, v: Any?): SharedPreferences.Editor { put[k] = v; return this }
            override fun putString(k: String, v: String?) = set(k, v)
            override fun putStringSet(k: String, v: MutableSet<String>?) = set(k, v)
            override fun putInt(k: String, v: Int) = set(k, v)
            override fun putLong(k: String, v: Long) = set(k, v)
            override fun putFloat(k: String, v: Float) = set(k, v)
            override fun putBoolean(k: String, v: Boolean) = set(k, v)
            override fun remove(k: String) = set(k, null)
            override fun clear(): SharedPreferences.Editor { map.clear(); return this }
            override fun apply() { for ((k, v) in put) if (v == null) map.remove(k) else map[k] = v }
            override fun commit(): Boolean { if ("lists" in put) listCommits.add(Thread.currentThread()); apply(); return true }
        }
    }

    private class Ctx(val dir: File) : ContextWrapper(null) {
        val prefs = ConcurrentHashMap<String, Prefs>()
        override fun getApplicationContext(): Context = this
        override fun getFilesDir(): File = dir
        override fun getCacheDir(): File = dir
        override fun getSharedPreferences(name: String, mode: Int) = prefs.getOrPut(name) { Prefs() }
    }

    private val dir = Files.createTempDirectory("store").toFile()
    private val ctx = Ctx(dir)
    private val main get() = ctx.getSharedPreferences("ipvio", 0)
    private var server: Server? = null

    private fun serve(route: (String, String) -> Pair<Int, String>?) = Server(route).also { server = it }

    /** The app as it starts with [urls] stored, the first one active. */
    private fun start(vararg urls: String) {
        main.map["lists"] = PlaylistListLogic.toJson(urls.mapIndexed { i, u -> PlaylistListLogic.Entry("List $i", u) })
        assertEquals(urls[0], PlaylistStore.savedUrl(ctx))
        main.listCommits.clear()
    }

    private fun reset() {
        PlaylistStore.lists.clear()
        PlaylistStore.active = 0
        for (f in listOf("inited", "initing")) PlaylistStore.javaClass.getDeclaredField(f).apply { isAccessible = true }.setBoolean(null, false)
    }

    @Before fun before() = reset()
    @After fun after() { server?.stop(); reset(); HostFailover.setGroups(emptyList()); dir.deleteRecursively() }

    private fun waitFor(ms: Long = 5_000, done: () -> Boolean): Boolean {
        val end = System.nanoTime() + ms * 1_000_000
        while (System.nanoTime() < end) { if (done()) return true; Thread.sleep(5) }
        return done()
    }

    private fun stored() = PlaylistListLogic.parse(main.getString("lists", null)).map { it.name }

    private fun order(url: String): Map<*, *> =
        PlaylistStore.javaClass.getDeclaredMethod("fetchOrder", Context::class.java, String::class.java).apply { isAccessible = true }.invoke(PlaylistStore, ctx, url) as Map<*, *>

    /** S2-15: the key press that renames or switches does not wait for the encryption and the storage. */
    @Test
    fun theListIsNotStoredOnTheThreadOfTheKeyPress() {
        start("http://a.example/1.m3u", "http://a.example/2.m3u")
        for (n in 1..20) { PlaylistStore.rename(ctx, 0, "Name $n"); PlaylistStore.activate(ctx, n % 2) }
        PlaylistStore.rename(ctx, 1, "Last")
        assertTrue(waitFor { stored() == listOf("Name 20", "Last") && main.getInt("active", -1) == 0 })
        assertFalse(Thread.currentThread() in main.listCommits)
    }

    /** S4-13: the category order is asked for with the identifier of the playlist. */
    @Test
    fun theCategoryOrderUsesTheIdentifierOfThePlaylist() {
        val s = serve { p, _ -> 200 to """[{"category_name":"${p.substringAfter("action=")} B"},{"category_name":"${p.substringAfter("action=")} A"}]""" }
        val url = s.base + "/get.php?username=u&password=p"
        start(url)
        assertEquals(6, order(url).size)
        assertEquals(setOf(PlaylistUaLogic.VLC), s.seen.map { it.second }.toSet())
        s.seen.clear()
        PlaylistStore.setNativeUa(ctx, url, true)
        assertEquals(6, order(url).size)
        assertEquals(setOf(PlaylistUaLogic.pick(true, BuildConfig.VERSION_NAME)), s.seen.map { it.second }.toSet())
    }

    /** S4-13: a provider that accepts only the value sent until now still gives its order, with one request more. */
    @Test
    fun aProviderThatKnowsOnlyTheOldIdentifierStillGivesTheOrder() {
        val s = serve { _, ua -> if (ua.startsWith("Mozilla/")) 200 to """[{"category_name":"A"}]""" else 403 to "no" }
        val url = s.base + "/get.php?username=u&password=p"
        start(url)
        assertEquals(mapOf("A" to 0), order(url))
        assertEquals(4, s.seen.size)
    }

    /** S4-13: the subscription end of another playlist is asked for with that playlist's identifier, not the active one's. */
    @Test
    fun anotherPlaylistIsAskedWithItsOwnIdentifier() {
        val s = serve { _, _ -> 200 to """{"user_info":{"auth":1,"status":"Active","exp_date":"1900000000"}}""" }
        val first = s.base + "/get.php?username=one&password=p"
        val second = s.base + "/get.php?username=two&password=p"
        start(first, second)
        PlaylistStore.setNativeUa(ctx, second, true)
        val own = PlaylistUaLogic.pick(true, BuildConfig.VERSION_NAME)
        assertNotNull(PlaylistStore.xtreamApi(ctx).expiry(XtreamLogic.fromUrl(second)!!))
        assertNotNull(PlaylistStore.xtreamApi(ctx).expiry(XtreamLogic.fromUrl(first)!!))
        assertEquals(listOf(own, PlaylistUaLogic.VLC), s.seen.map { it.second })
    }

    /** S4-21: "Cancel" ends the request the portal does not answer (before: up to 60 s until it timed out). */
    @Test
    fun cancelEndsTheRunningPortalRequest() = runBlocking {
        val s = serve { p, _ -> if ("action=get_all_channels" in p) null else 200 to """{"js":{"token":"abc"}}""" }
        val url = StalkerLogic.source(s.base + "/portal.php", "00:1A:79:00:00:01")!!.encode()
        start(url)
        val load = async(Dispatchers.Default) { runCatching { PlaylistStore.refreshCacheOnly(ctx, url) } }
        assertTrue(s.waiting.await(10, TimeUnit.SECONDS))
        PlaylistStore.cancel()
        assertNotNull(withTimeoutOrNull(5_000) { load.await() })
        assertFalse(PlaylistStore.loadRunning)
    }

    /** S4-24: what a load that was ended with the app left behind goes, a file of today stays. */
    @Test
    fun oldPartFilesAreRemovedWhenALoadStarts() {
        val tmp = File(System.getProperty("java.io.tmpdir")!!)
        val old = listOf(File(tmp, "ipvio_vod1580.part"), File(tmp, "ipvio_ser1580.part"))
        val today = File(tmp, "ipvio_vod1581.part")
        val other = File(tmp, "other1580.part")
        try {
            for (f in old + today + other) { f.writeText("x"); if (f != today) f.setLastModified(System.currentTimeMillis() - 2 * 86_400_000L) }
            val s = serve { _, _ -> 200 to """{"user_info":{"auth":1,"status":"Active"}}""" }
            runCatching { XtreamApi(Net.base, "x").write(XtreamLogic.Acct(s.base, "u", "p"), java.io.StringWriter()) }
            assertEquals(listOf(false, false, true, true), (old + today + other).map { it.exists() })
        } finally {
            (old + today + other).forEach { it.delete() }
        }
    }
}
