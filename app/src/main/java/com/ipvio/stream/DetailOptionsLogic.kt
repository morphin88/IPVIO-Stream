package com.ipvio.stream

/**
 * T-216 (finding F9 of the styles plan): when the series page shows its options row (quality, language, source and the hint
 * "applies to all episodes"). Pure Kotlin without Android imports, so a JVM test can cover it.
 */
object DetailOptionsLogic {
    /**
     * The row is shown only when some episode has several versions ([multi]) and at least one of its dropdowns has a choice
     * (more than one quality, language or source). Before, a series with several versions but one choice in each dropdown
     * showed the hint alone, with nothing it applied to.
     */
    fun showOptionsRow(multi: Boolean, qualityCount: Int, langCount: Int, sourceCount: Int): Boolean =
        multi && (qualityCount > 1 || langCount > 1 || sourceCount > 1)
}
