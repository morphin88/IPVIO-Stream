package com.ipvio.stream

import java.util.concurrent.atomic.AtomicInteger

/**
 * T-590: changes the language of the app after its dictionary was read in the background, so the first text in the new language does
 * not read it on the main thread. The last choice wins. [background] and [main] run a block there. Pure logic.
 */
class LangSwitchLogic(private val background: (() -> Unit) -> Unit, private val main: (() -> Unit) -> Unit) {
    private val turn = AtomicInteger()

    /** Language code that was chosen and is not shown yet; null = none. */
    @Volatile var waiting: String? = null
        private set

    /** Runs [prepare] in the background, then [show] on the main thread, unless another choice or [cancel] came in between. */
    fun start(code: String, prepare: () -> Unit, show: () -> Unit) {
        val mine = turn.incrementAndGet()
        waiting = code
        background {
            runCatching(prepare)   // without the dictionary the first text reads it, as before
            main { if (turn.get() == mine) { waiting = null; show() } }
        }
    }

    fun cancel() { turn.incrementAndGet(); waiting = null }
}
