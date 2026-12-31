package com.ipvio.stream

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.StringWriter
import java.util.Collections

/** T-730: [XtreamApi.write] against a provider that sends valid but much too short lists (reported: 6 of 37,192 movies). */
class XtreamShortListTest {
    private val cats = 10
    private val perCat = 4
    private val acct = XtreamLogic.Acct("http://example.invalid", "u", "p")

    /** One request as the provider sees it: the action, the category (null = whole list), how often it was asked so far (from 1). */
    private class Ask(val action: String, val category: String?, val nth: Int)

    /** [answer] null = the normal, complete answer; "HTTP 500" = this error code. */
    private inner class Provider(val connections: Int = 3, val answer: (Ask) -> String?) {
        val asked: MutableList<String> = Collections.synchronizedList(ArrayList<String>())
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val url = chain.request().url
            val action = url.queryParameter("action") ?: "login"
            val cat = url.queryParameter("category_id")
            val name = action + (if (cat != null) ":$cat" else "")
            val nth = synchronized(asked) { asked.add(name); asked.count { it == name } }
            val body = answer(Ask(action, cat, nth)) ?: normal(action, cat)
            if (body == "TIMEOUT") throw java.net.SocketTimeoutException()
            val code = if (body.startsWith("HTTP ")) body.substring(5).toInt() else 200
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(code).message("x")
                .body(body.toResponseBody("application/json".toMediaType())).build()
        }.build()

        private fun normal(action: String, cat: String?): String = when {
            action == "login" -> """{"user_info":{"auth":1,"status":"Active","max_connections":"$connections"}}"""
            action.endsWith("_categories") -> (1..cats).joinToString(",", "[", "]") { """{"category_id":"$it","category_name":"Group $it"}""" }
            else -> entries(action, if (cat == null) (1..cats).toList() else listOf(cat.toInt()), perCat)
        }
    }

    private fun entries(action: String, of: List<Int>, each: Int): String = of.flatMap { c -> (1..each).map { c to c * 100 + it } }
        .joinToString(",", "[", "]") { (c, id) -> """{"${if (action == "get_series") "series_id" else "stream_id"}":$id,"name":"T $id","category_id":"$c"}""" }

    private class Loaded(val n: Int, val live: Int, val movies: Int, val series: Int, val short: Boolean)

    private fun load(p: Provider): Loaded {
        val api = XtreamApi(p.client, "test")
        val w = StringWriter()
        val n = api.write(acct, w)
        val urls = w.toString().lines().filter { it.startsWith("http") }
        assertEquals("no entry twice", urls.size, urls.toSet().size)
        assertEquals(n, urls.size)
        return Loaded(n, urls.count { "/live/" in it }, urls.count { "/movie/" in it }, urls.count { "/series/" in it }, api.shortList)
    }

    private val full = cats * perCat

    @Test fun completeListsNeedNoFurtherRequest() {
        for (connections in 1..3) {
            val p = Provider(connections) { null }
            val l = load(p)
            assertEquals(listOf(full, full, full), listOf(l.live, l.movies, l.series))
            assertFalse(l.short)
            assertEquals("login, three category lists, three lists", 7, p.asked.size)
        }
    }

    @Test fun shortAnswerNextToOtherRequestsIsFetchedAgainAlone() {
        val p = Provider { if (it.action in setOf("get_vod_streams", "get_series") && it.category == null && it.nth == 1) entries(it.action, listOf(1), 3) else null }
        val l = load(p)
        assertEquals(listOf(full, full, full), listOf(l.live, l.movies, l.series))
        assertFalse(l.short)
        assertEquals(2, p.asked.count { it == "get_vod_streams" })
    }

    @Test fun alwaysShortWholeListIsFilledByCategory() {
        for (connections in 1..3) {
            val p = Provider(connections) { if (it.action.startsWith("get_") && !it.action.endsWith("categories") && it.category == null) entries(it.action, listOf(1), perCat) else null }
            val l = load(p)
            assertEquals(listOf(full, full, full), listOf(l.live, l.movies, l.series))
            assertFalse(l.short)
        }
    }

    @Test fun emptyWholeListIsFilledByCategory() {
        val l = load(Provider { if (it.action == "get_vod_streams" && it.category == null) "[]" else null })
        assertEquals(full, l.movies)
        assertFalse(l.short)
    }

    @Test fun shortListWithoutFurtherAnswersIsKeptAndReported() {
        val l = load(Provider(1) { if (it.action != "get_vod_streams") null else if (it.category == null) entries(it.action, listOf(1), 3) else "HTTP 500" })
        assertEquals(3, l.movies)
        assertEquals(full, l.live)
        assertTrue(l.short)
    }

    @Test fun afterATimeoutNothingMoreIsAsked() {
        val p = Provider(1) { if (it.action != "get_vod_streams") null else if (it.category == null) entries(it.action, listOf(1), 3) else "TIMEOUT" }
        val l = load(p)
        assertEquals(3, l.movies)
        assertTrue(l.short)
        assertEquals(1, p.asked.count { it.startsWith("get_vod_streams:") })
    }

    @Test fun emptyCategoriesOfTheProviderAreNoShortList() {
        val p = Provider { if (it.action != "get_vod_streams") null else if (it.category == null || it.category == "1") entries(it.action, listOf(1), 3) else "[]" }
        val l = load(p)
        assertEquals(3, l.movies)
        assertFalse(l.short)
        assertTrue("three probes at most", p.asked.count { it.startsWith("get_vod_streams:") } <= 3)
    }

    @Test fun providerThatIgnoresTheCategoryAddsNothingTwice() {
        val l = load(Provider { if (it.action == "get_vod_streams") entries(it.action, listOf(1), 3) else null })
        assertEquals(3, l.movies)
        assertFalse(l.short)
    }

    @Test fun failedCategoryListIsAskedAgain() {
        val l = load(Provider { if (it.action == "get_vod_categories" && it.nth == 1) "HTTP 503" else null })
        assertEquals(full, l.movies)
        assertFalse(l.short)
    }

    @Test fun missingCategoryListIsReported() {
        val l = load(Provider(1) { if (it.action == "get_vod_categories") "HTTP 503" else if (it.action == "get_vod_streams") "[]" else null })
        assertEquals(0, l.movies)
        assertTrue(l.short)
    }

    @Test fun liveOnlyProviderStaysAsBefore() {
        val l = load(Provider { if ("vod" in it.action || "series" in it.action) "[]" else null })
        assertEquals(listOf(full, 0, 0), listOf(l.live, l.movies, l.series))
        assertFalse(l.short)
    }
}
