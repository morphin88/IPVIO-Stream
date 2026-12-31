package com.ipvio.stream

import java.security.MessageDigest

/** Detection of adult content and PIN check (without Android, testable). */
object ParentalLogic {
    private val GROUP_RE = Regex(
        """(?i)(^|[^a-z0-9])(xxx|porn\w*|adult\w*|erotic\w*|erotik\w*|sex|nsfw|hentai|erwachsene\w*|fsk ?18|ab 18|for adults|18\s?\+|\+\s?18)($|[^a-z0-9])"""
    )
    private val TITLE_RE = Regex("""(?i)(^|[^a-z0-9])(xxx|porn\w*|hentai|nsfw|18\s?\+|\[adult\]|\(adult\))($|[^a-z0-9])""")

    fun isAdult(group: String, title: String): Boolean =
        GROUP_RE.containsMatchIn(group) || TITLE_RE.containsMatchIn(title)

    /** T-712: the same for a title of the playlist, plus the live channels the open channel data marks ([KnownChannels]). */
    fun isAdult(i: Item): Boolean = isAdult(i.group, i.title) || KnownChannels.isAdult(i)

    fun hash(pin: String, salt: String): String {
        val d = MessageDigest.getInstance("SHA-256").digest((salt + ":" + pin).toByteArray(Charsets.UTF_8))
        return d.joinToString("") { "%02x".format(it) }
    }

    fun validPin(pin: String): Boolean = pin.length == 4 && pin.all { it in '0'..'9' }

    fun check(pin: String, salt: String, expected: String): Boolean = validPin(pin) && hash(pin, salt) == expected

    /** T-078: a new PIN is confirmed when both entries are valid and equal. */
    fun confirmed(first: String, second: String): Boolean = validPin(first) && first == second

    /**
     * the profiles whose PIN a change from [from] to [to] asks for, in this order: the locked profile that is left
     * ([fromLocked], the rule before), then the profile that is opened when it has a PIN ([toHasPin]). Before, nothing
     * asked for the second one, although the settings say that a profile with a PIN opens only with that PIN.
     */
    fun pinsToSwitch(from: Int, to: Int, fromLocked: Boolean, toHasPin: Boolean): List<Int> {
        if (from == to) return emptyList()
        val out = ArrayList<Int>(2)
        if (fromLocked) out.add(from)
        if (toHasPin) out.add(to)
        return out
    }
}

/** Protection against guessing the PIN: after [maxFails] failed attempts, input is locked for [lockMs]. */
class PinGuard(private val maxFails: Int = 5, private val lockMs: Long = 60_000L) {
    private var fails = 0
    private var lockedUntil = 0L

    /** Remaining lock time in seconds (0 = input allowed). */
    fun waitSec(now: Long): Long = if (now >= lockedUntil) 0L else (lockedUntil - now + 999) / 1000

    /** Report the result of an attempt. Returns true if locked from now on. */
    fun record(ok: Boolean, now: Long): Boolean {
        if (ok) { fails = 0; lockedUntil = 0L; return false }
        fails++
        if (fails >= maxFails) { fails = 0; lockedUntil = now + lockMs; return true }
        return false
    }
}
