package com.ipvio.stream

/**
 * T-334: item height and gap of the vertical sidebar so that every entry fits on screen without scrolling.
 * Pure logic without Android imports, so JVM tests can cover it. All sizes are design pixels (see [Design]).
 */
object SidebarFitLogic {
    /** Fixed part above the entries: top padding 22 + brand mark 48 + spacer 34. */
    const val HEADER = 104f
    /** Space under the phone-search entry (its height is added per step). */
    const val FOOTER_PAD = 22f

    /** Item height and gap between items. */
    data class Step(val itemH: Float, val gap: Float)

    /** From the roomy default to the most compact step. Icons are 26 and text 19 design px, so 36 still holds them. */
    val STEPS = listOf(Step(56f, 10f), Step(48f, 6f), Step(44f, 4f), Step(40f, 2f), Step(36f, 2f))

    /** Height the column needs for [count] entries (plus the phone-search entry at the bottom) at [step]. */
    fun needed(count: Int, step: Step): Float =
        HEADER + count * step.itemH + (count - 1).coerceAtLeast(0) * step.gap + step.itemH + FOOTER_PAD

    /** The roomiest step that fits into [availableDesignPx]; the most compact one when none fits. */
    fun choose(availableDesignPx: Float, count: Int): Step =
        STEPS.firstOrNull { needed(count, it) <= availableDesignPx } ?: STEPS.last()
}
