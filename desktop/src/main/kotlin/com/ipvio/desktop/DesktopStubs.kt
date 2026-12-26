package com.ipvio.stream

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit

// Desktop versions of three app objects that the shared StalkerApi uses. The Android files of the same names
// (Net.kt, TlsFallback.kt, PlaylistStore.kt) depend on Android and are not shared.

/** One HTTP client for the whole app (the Android one also adds a custom DNS and backup servers). */
object Net {
    val base: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
}

/** The Android app can ask the user to accept a certificate mismatch; the desktop app does not do this yet. */
object TlsFallback {
    fun interceptor(): Interceptor = Interceptor { it.proceed(it.request()) }
}

/** Logins the shared code looks up by key (StalkerApi finds the portal data of a "stalker://" address here). */
object PlaylistStore {
    /** Same text as the TV app (the shared Stalker code throws it when a list arrives incomplete). */
    const val MSG_INCOMPLETE = "Die Playlist kam nur unvollständig an. Bitte später erneut versuchen."

    class PL(val url: String, val name: String = url)

    val lists: MutableList<PL> = CopyOnWriteArrayList()
    var active: Int = 0

    /** Items of the loaded list; the desktop window keeps its own list until the real store is ported. */
    val channels: List<Item> = emptyList()
    fun savedUrl(c: android.content.Context): String? = lists.getOrNull(active)?.url
    suspend fun reapplyLanguages(c: android.content.Context): Boolean = true
    fun switchAsync(c: android.content.Context, i: Int) { active = i }
    fun showDemo(items: List<Item>) { }
    fun clearDemo() { }

    fun register(url: String) {
        if (lists.none { it.url == url }) lists.add(PL(url))
    }
}
