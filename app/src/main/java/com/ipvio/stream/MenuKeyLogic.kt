package com.ipvio.stream

/** T-590: what the Menu key does on a card or row (`favKeys`, `menuKeys`). Pure logic. */
object MenuKeyLogic {
    /**
     * Only the press itself acts. Android repeats a held key about 20 times a second; in "Continue watching" the next title moves
     * under the cursor after each removal, so the repeats removed one title after the other.
     */
    fun acts(repeatCount: Int): Boolean = repeatCount == 0
}
