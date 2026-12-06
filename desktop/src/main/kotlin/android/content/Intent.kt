package android.content

/** Desktop stand-ins for Android classes that appear in shared files; they do nothing here. */
class Intent(val action: String? = null) {
    constructor(c: Context, cls: Class<*>) : this(null)
    fun addFlags(f: Int): Intent = this
    companion object {
        const val ACTION_BOOT_COMPLETED = "android.intent.action.BOOT_COMPLETED"
        const val FLAG_ACTIVITY_NEW_TASK = 0x10000000
    }
}

abstract class BroadcastReceiver {
    abstract fun onReceive(c: Context, i: Intent)
}
