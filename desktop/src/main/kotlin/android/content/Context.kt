package android.content

import java.io.File

/**
 * Desktop stand-in for the Android class (T-079). It carries only what the shared TV-app code calls: settings files
 * ([getSharedPreferences], stored under `%APPDATA%\IPVIO Stream Desktop\prefs`), the app folders and a few no-ops.
 * Not Android: nothing else of the Android API exists here.
 */
open class Context {
    val applicationContext: Context get() = this
    val packageName: String get() = "com.ipvio.stream"
    val filesDir: File get() = File(Prefs.home(), "files").also { it.mkdirs() }
    val cacheDir: File get() = File(Prefs.home(), "cache").also { it.mkdirs() }

    fun getSharedPreferences(name: String, mode: Int): SharedPreferences = Prefs.open(name)
    fun startActivity(i: Intent) { }

    companion object { const val MODE_PRIVATE = 0 }
}
