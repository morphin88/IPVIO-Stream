package com.ipvio.stream

/**
 * T-160b: keys of the phone remote (`/api/key?k=…`), pure parts without Android. Only the names in [Key] are accepted;
 * anything else is ignored. The TV decides what a key does: arrows, OK, Back, Play/Pause and the channel keys are passed
 * to the app window like a key of the real remote (see [RemoteHub]); the colour keys and the area keys run an
 * action of [ColourKeyLogic].
 */
object RemoteKeyLogic {
    enum class Key(val wire: String) {
        UP("up"), DOWN("down"), LEFT("left"), RIGHT("right"), OK("ok"), BACK("back"),
        PLAY_PAUSE("playpause"), CH_UP("chup"), CH_DOWN("chdown"), MUTE("mute"),
        RED("red"), GREEN("green"), YELLOW("yellow"), BLUE("blue"),
        LIVE("live"), GUIDE("guide"), MOVIES("movies"), SERIES("series"), SPORT("sport");

        /** Passed to the window as a key event (not an app action). */
        val injected: Boolean get() = this in INJECTED

        /** One of the four colour keys. */
        val colour: Int get() = when (this) { RED -> 0; GREEN -> 1; YELLOW -> 2; BLUE -> 3; else -> -1 }
    }

    private val INJECTED = setOf(Key.UP, Key.DOWN, Key.LEFT, Key.RIGHT, Key.OK, Key.BACK, Key.PLAY_PAUSE, Key.CH_UP, Key.CH_DOWN)

    /** Highest repeat count the phone may send for a held key. */
    const val MAX_REPEAT = 50

    fun parse(name: String?): Key? = Key.entries.firstOrNull { it.wire == name }

    /** Repeat count of a held key ("r"), 0 when missing or not a number, limited to [MAX_REPEAT]. */
    fun repeat(v: String?): Int = (v?.toIntOrNull() ?: 0).coerceIn(0, MAX_REPEAT)

    /** Area keys of the phone page as actions (the same actions a colour key can run). */
    fun areaAction(k: Key): ColourKeyLogic.Action? = when (k) {
        Key.LIVE -> ColourKeyLogic.Action.LIVE
        Key.GUIDE -> ColourKeyLogic.Action.GUIDE
        Key.MOVIES -> ColourKeyLogic.Action.MOVIES
        Key.SERIES -> ColourKeyLogic.Action.SERIES
        Key.SPORT -> ColourKeyLogic.Action.SPORTS
        Key.MUTE -> ColourKeyLogic.Action.MUTE
        else -> null
    }

    /**
     * Token bucket: at most [burst] keys at once, refilled with [perSecond] keys per second. A held arrow on the phone
     * sends about 6 keys per second, so normal use never reaches the limit; a flood from the network is dropped.
     * Thread-safe (every request runs on its own server thread).
     */
    class Limiter(private val perSecond: Double = 12.0, private val burst: Double = 20.0, private val now: () -> Long = System::currentTimeMillis) {
        private var tokens = burst
        private var last = -1L

        @Synchronized fun allow(): Boolean {
            val t = now()
            if (last >= 0) tokens = minOf(burst, tokens + (t - last).coerceAtLeast(0) * perSecond / 1000.0)
            last = t
            if (tokens < 1.0) return false
            tokens -= 1.0
            return true
        }
    }
}
