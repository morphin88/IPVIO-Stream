package android.content

import java.io.File
import java.util.Properties

/** Desktop stand-in for the Android interface; only the methods the shared code uses. */
interface SharedPreferences {
    val all: Map<String, Any?>
    fun contains(key: String): Boolean
    fun getString(key: String, def: String?): String?
    fun getInt(key: String, def: Int): Int
    fun getLong(key: String, def: Long): Long
    fun getFloat(key: String, def: Float): Float
    fun getBoolean(key: String, def: Boolean): Boolean
    fun getStringSet(key: String, def: Set<String>?): Set<String>?
    fun edit(): Editor

    interface Editor {
        fun putString(key: String, v: String?): Editor
        fun putInt(key: String, v: Int): Editor
        fun putLong(key: String, v: Long): Editor
        fun putFloat(key: String, v: Float): Editor
        fun putBoolean(key: String, v: Boolean): Editor
        fun putStringSet(key: String, v: Set<String>?): Editor
        fun remove(key: String): Editor
        fun clear(): Editor
        fun apply()
        fun commit(): Boolean
    }
}

/**
 * One settings file = one `.properties` file. Values keep their type as a one-letter prefix ("i:5", "b:true", "s:text",
 * "S:a\u001Fb"). Reads come from memory; every change is written at once (small files, one process).
 */
internal object Prefs {
    private val open = HashMap<String, FilePrefs>()
    fun home(): File {
        val base = System.getenv("APPDATA")?.takeIf { it.isNotBlank() } ?: (System.getProperty("user.home") + File.separator + ".config")
        return File(base, "IPVIO Stream Desktop").also { it.mkdirs() }
    }
    @Synchronized fun open(name: String): SharedPreferences =
        open.getOrPut(name) { FilePrefs(File(File(home(), "prefs").also { it.mkdirs() }, name.replace(Regex("[^A-Za-z0-9_.-]"), "_") + ".properties")) }
}

internal class FilePrefs(private val file: File) : SharedPreferences {
    private val data = LinkedHashMap<String, Any?>()
    init {
        runCatching {
            if (file.exists()) {
                val p = Properties(); file.inputStream().use { p.load(it) }
                for (k in p.stringPropertyNames()) decode(p.getProperty(k))?.let { data[k] = it }
            }
        }
    }
    private fun decode(s: String): Any? {
        if (s.length < 2 || s[1] != ':') return null
        val v = s.substring(2)
        return runCatching {
            when (s[0]) {
                's' -> v; 'i' -> v.toInt(); 'l' -> v.toLong(); 'f' -> v.toFloat(); 'b' -> v.toBoolean()
                'S' -> if (v.isEmpty()) emptySet() else v.split('\u001F').toSet()
                else -> null
            }
        }.getOrNull()
    }
    private fun encode(v: Any): String = when (v) {
        is String -> "s:$v"; is Int -> "i:$v"; is Long -> "l:$v"; is Float -> "f:$v"; is Boolean -> "b:$v"
        is Set<*> -> "S:" + v.joinToString("\u001F"); else -> "s:$v"
    }
    @Synchronized private fun save() {
        runCatching {
            val p = Properties(); data.forEach { (k, v) -> if (v != null) p.setProperty(k, encode(v)) }
            val tmp = File(file.path + ".tmp")
            tmp.outputStream().use { p.store(it, null) }
            if (!tmp.renameTo(file)) { file.delete(); tmp.renameTo(file) }
        }
    }
    override val all: Map<String, Any?> get() = synchronized(this) { LinkedHashMap(data) }
    @Synchronized override fun contains(key: String) = data.containsKey(key)
    @Synchronized override fun getString(key: String, def: String?) = data[key] as? String ?: def
    @Synchronized override fun getInt(key: String, def: Int) = data[key] as? Int ?: def
    @Synchronized override fun getLong(key: String, def: Long) = data[key] as? Long ?: (data[key] as? Int)?.toLong() ?: def
    @Synchronized override fun getFloat(key: String, def: Float) = data[key] as? Float ?: def
    @Synchronized override fun getBoolean(key: String, def: Boolean) = data[key] as? Boolean ?: def
    @Suppress("UNCHECKED_CAST")
    @Synchronized override fun getStringSet(key: String, def: Set<String>?) = data[key] as? Set<String> ?: def

    override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
        private val puts = LinkedHashMap<String, Any?>(); private val removes = HashSet<String>(); private var wipe = false
        override fun putString(key: String, v: String?) = apply { puts[key] = v }
        override fun putInt(key: String, v: Int) = apply { puts[key] = v }
        override fun putLong(key: String, v: Long) = apply { puts[key] = v }
        override fun putFloat(key: String, v: Float) = apply { puts[key] = v }
        override fun putBoolean(key: String, v: Boolean) = apply { puts[key] = v }
        override fun putStringSet(key: String, v: Set<String>?) = apply { puts[key] = v?.toSet() }
        override fun remove(key: String) = apply { removes += key }
        override fun clear() = apply { wipe = true }
        override fun apply() { commit() }
        override fun commit(): Boolean = synchronized(this@FilePrefs) {
            if (wipe) data.clear()
            removes.forEach { data.remove(it) }
            puts.forEach { (k, v) -> if (v == null) data.remove(k) else data[k] = v }
            save(); true
        }
    }
}
