package android.util

/** T-607: the class in the Android stubs throws on every call; the backup seals its sign-ins with it. Only what the app uses. */
object Base64 {
    const val NO_WRAP = 2

    @JvmStatic fun encodeToString(b: ByteArray, flags: Int): String = java.util.Base64.getEncoder().encodeToString(b)
    @JvmStatic fun decode(s: String, flags: Int): ByteArray = java.util.Base64.getMimeDecoder().decode(s)
}
