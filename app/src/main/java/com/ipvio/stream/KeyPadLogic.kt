package com.ipvio.stream

/** T-391: keys of the number pad for a PIN or a year. Pure logic; checking a PIN and its lock-out live in [Parental]. */
object KeyPadLogic {
    sealed class Key {
        data class Digit(val d: Char) : Key()
        data object Delete : Key()
        data object Cancel : Key()
    }

    /** Same arrangement as on a remote control: 1 to 9, then Delete, 0, Cancel. */
    val ROWS: List<List<Key>> = listOf("123", "456", "789").map { r -> r.map { Key.Digit(it) } } + listOf(listOf(Key.Delete, Key.Digit('0'), Key.Cancel))

    const val LENGTH = 4

    fun add(text: String, d: Char): String = if (text.length < LENGTH && d in '0'..'9') text + d else text

    /** Digit of a remote's number key or of a keyboard's number block (Android key codes 7 to 16 and 144 to 153), else null. */
    fun digitOf(keyCode: Int): Char? = when (keyCode) {
        in 7..16 -> '0' + (keyCode - 7)
        in 144..153 -> '0' + (keyCode - 144)
        else -> null
    }
}
