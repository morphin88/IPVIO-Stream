package com.ipvio.stream

/**
 * T-217 (finding F11 of the styles plan): room the home header keeps free at its right end while the genre detection card
 * ([MetaBadge], drawn over the screen at the top right) is visible, so the bell and profile buttons are not covered.
 * Pure Kotlin without Android imports; all values in dp.
 */
object HeaderRoomLogic {
    /** Space between the header buttons and the card. */
    const val GAP_DP = 12f

    /** Card width + the card's distance to the right screen edge + [gap] − the header's own right padding; never negative. */
    fun reserveDp(cardWidth: Float, cardEnd: Float, headerEnd: Float, gap: Float = GAP_DP): Float =
        (cardWidth + cardEnd + gap - headerEnd).coerceAtLeast(0f)
}
