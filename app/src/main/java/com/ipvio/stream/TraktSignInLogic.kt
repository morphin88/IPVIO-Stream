package com.ipvio.stream

/** T-562: rules for the stored Trakt sign-in while a sync runs. No Android imports, so JVM tests can cover it. */
object TraktSignInLogic {
    /** Why the access could not be renewed. */
    enum class Failure { REFUSED, UNREACHABLE, CHANGED }

    /** Answers of the token endpoint that mean "sign in again". Everything else (408, 429, 5xx …) may work later. */
    fun isRefusal(code: Int): Boolean = code == 400 || code == 401

    /** [code]: answer of the token endpoint, null = none (offline). [same]: the sign-in the sync started with is still stored. */
    fun failure(code: Int?, same: Boolean): Failure = when {
        !same -> Failure.CHANGED
        code != null && isRefusal(code) -> Failure.REFUSED
        else -> Failure.UNREACHABLE
    }

    /**
     * The one place the sign-in is stored in. Every change goes through here, so a sync that renews its access cannot
     * bring back a sign-in that was removed or replaced in the meantime.
     */
    class Slot {
        /** A new sign-in, or its removal: always. */
        fun set(write: () -> Boolean): Boolean = synchronized(this) { write() }

        /** A renewal: only while [expected] is still what is stored. Returns whether it was. */
        fun replace(expected: String, read: () -> String?, write: () -> Unit): Boolean =
            synchronized(this) { (read() == expected).also { if (it) write() } }
    }
}
