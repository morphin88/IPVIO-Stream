package com.ipvio.stream

/**
 * T-176 (issue #243, option C): letter layers of the app's own search keyboard. Latin (QWERTY) and "special letters" exist for
 * every language; Arabic is added as the first layer when the app language is Arabic. The layer key steps through
 * the layers of the language. No Android imports.
 */
object KeyboardLayersLogic {
    const val LATIN = "latin"
    const val SPECIAL = "special"
    const val ARABIC = "ar"

    /**
     * Arabic letters, three rows of 11 (rows are mirrored by the right-to-left layout, so the first letter of a row is at the right,
     * as on an Arabic keyboard). Hamza forms of alef (أ إ آ) are left out: the search folds them to alef ([SearchIndex.norm]);
     * ة, ى and ء are letters of their own and are on the keyboard.
     */
    val ARABIC_ROWS = listOf("ضصثقفغعهخحج", "شسيبلاتنمكط", "ئءؤرىةوزظدذ")

    /** Layers in the order the layer key steps through them. */
    fun layers(langCode: String): List<String> =
        if (langCode == "ar") listOf(ARABIC, LATIN, SPECIAL) else listOf(LATIN, SPECIAL)

    fun initial(langCode: String): String = layers(langCode).first()

    /** The layer after [current]; a layer the language does not have gives its first layer. */
    fun next(langCode: String, current: String): String {
        val l = layers(langCode)
        val i = l.indexOf(current)
        return if (i < 0) l.first() else l[(i + 1) % l.size]
    }

    /** Label of the layer key: it names the layer that a press switches to. */
    fun keyLabel(layer: String): String = when (layer) {
        ARABIC -> "ع"
        SPECIAL -> "äöü"
        else -> "abc"
    }
}
