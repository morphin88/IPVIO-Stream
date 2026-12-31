package com.ipvio.stream

import java.security.SecureRandom
import java.util.concurrent.atomic.AtomicInteger

/**
 * T-655: the access code of a phone server and its failed-attempt lock. While the phone remote runs, every further server
 * ([PhoneImport] of a settings page) takes over its gate. Before, the remote (port 8765) and, for example, the API keys page
 * (port 8766) had two codes: the code on the TV was "wrong" on the page the phone already had open. Because the code is the
 * same, the lock is shared too, so a second port gives nobody more attempts. No Android imports.
 */
class PhoneGate(val code: String = PhoneImportLogic.newCode(SecureRandom()), private val now: () -> Long = System::currentTimeMillis) {
    private val fails = AtomicInteger(0)
    @Volatile private var lockedAt = 0L

    /** 200 = right code, 403 = wrong code, 429 = locked. */
    @Synchronized
    fun check(given: String?): Int = when {
        locked() -> 429
        given.orEmpty().trim() != code -> {
            // one check at a time (T-667), so parallel guesses cannot pass the lock; the lock ends after one minute without new attempts
            if (fails.get() >= MAX_FAILS) fails.set(0)
            if (fails.incrementAndGet() >= MAX_FAILS) lockedAt = now()
            403
        }
        else -> { fails.set(0); 200 }
    }

    fun locked(): Boolean = fails.get() >= MAX_FAILS && now() - lockedAt < LOCK_MS

    companion object {
        const val MAX_FAILS = 5
        const val LOCK_MS = 60_000L

        /** The gate of the running phone remote, null while it is off (set by [RemoteHub]). */
        @Volatile var remote: PhoneGate? = null

        /** The gate of a new server: the remote's while it runs, otherwise its own. */
        fun forNewServer(): PhoneGate = remote ?: PhoneGate()
    }
}
