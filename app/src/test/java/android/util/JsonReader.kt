package android.util

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import org.json.JSONTokener
import java.io.Closeable
import java.io.IOException
import java.io.Reader

/**
 * T-730: test double of Android's JsonReader (the android.jar of JVM tests only has stubs), so the requests of `XtreamApi` can be
 * tested. Only what `XtreamApi` uses. The text is read as a whole; broken or cut-off JSON is an IOException, as on Android.
 */
class JsonReader(private val source: Reader) : Closeable {
    @Suppress("unused") var isLenient = false

    private class Ev(val token: JsonToken, val value: String = "")

    private val events: List<Ev> by lazy {
        val out = ArrayList<Ev>()
        fun walk(v: Any?) {
            when (v) {
                is JSONObject -> {
                    out.add(Ev(JsonToken.BEGIN_OBJECT))
                    for (k in v.keys()) { out.add(Ev(JsonToken.NAME, k)); walk(v.get(k)) }
                    out.add(Ev(JsonToken.END_OBJECT))
                }
                is JSONArray -> {
                    out.add(Ev(JsonToken.BEGIN_ARRAY))
                    for (i in 0 until v.length()) walk(v.get(i))
                    out.add(Ev(JsonToken.END_ARRAY))
                }
                is Boolean -> out.add(Ev(JsonToken.BOOLEAN, v.toString()))
                is Number -> out.add(Ev(JsonToken.NUMBER, v.toString()))
                is String -> out.add(Ev(JsonToken.STRING, v))
                else -> out.add(Ev(JsonToken.NULL))
            }
        }
        try { walk(JSONTokener(source.readText()).nextValue()) } catch (e: JSONException) { throw IOException(e) }
        out
    }
    private var at = 0

    fun peek(): JsonToken = if (at < events.size) events[at].token else JsonToken.END_DOCUMENT
    fun hasNext(): Boolean = peek() != JsonToken.END_ARRAY && peek() != JsonToken.END_OBJECT
    private fun take(vararg t: JsonToken): String { check(peek() in t) { "expected ${t.toList()}, was ${peek()}" }; return events[at++].value }
    fun beginArray() { take(JsonToken.BEGIN_ARRAY) }
    fun endArray() { take(JsonToken.END_ARRAY) }
    fun beginObject() { take(JsonToken.BEGIN_OBJECT) }
    fun endObject() { take(JsonToken.END_OBJECT) }
    fun nextName(): String = take(JsonToken.NAME)
    fun nextString(): String = take(JsonToken.STRING, JsonToken.NUMBER)
    fun nextBoolean(): Boolean = take(JsonToken.BOOLEAN).toBoolean()
    fun skipValue() {
        var depth = 0
        do {
            when (events[at++].token) {
                JsonToken.BEGIN_ARRAY, JsonToken.BEGIN_OBJECT -> depth++
                JsonToken.END_ARRAY, JsonToken.END_OBJECT -> depth--
                else -> {}
            }
        } while (depth > 0)
    }
    override fun close() = source.close()
}
