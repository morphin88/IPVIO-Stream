package com.ipvio.stream

/**
 * T-721: ready-made profile pictures, drawn from a few shapes (no files, no downloads, no Android imports). Coordinates run
 * from 0 to 100, colours are 0xRRGGBB. The position in [PICS] + 1 is stored, so pictures are only appended.
 */
object ProfilePicLogic {
    /** No picture: the first letter of the name, as before. */
    const val NONE = 0

    enum class Kind { OVAL, POLY, ARC }

    /** OVAL: centre x, y, radius x, y. POLY: points x, y. ARC: like OVAL, then start angle, sweep and line width. */
    class Shape(val kind: Kind, val color: Int, vararg val n: Float)

    /** [name] is the German text (translation key), [back] the colour behind the picture. */
    class Pic(val name: String, val back: Int, val shapes: List<Shape>)

    private fun o(c: Int, x: Float, y: Float, rx: Float, ry: Float = rx) = Shape(Kind.OVAL, c, x, y, rx, ry)
    private fun p(c: Int, vararg n: Float) = Shape(Kind.POLY, c, *n)
    private fun a(c: Int, x: Float, y: Float, rx: Float, ry: Float, start: Float, sweep: Float, w: Float = 3f) = Shape(Kind.ARC, c, x, y, rx, ry, start, sweep, w)

    private const val INK = 0x1B1F2A
    private const val WHITE = 0xFFFFFF
    private fun eyes(y: Float, dx: Float = 14f, r: Float = 4.5f) = listOf(o(INK, 50 - dx, y, r), o(INK, 50 + dx, y, r))
    private fun smile(y: Float) = listOf(a(INK, 44f, y, 6f, 5f, 0f, 180f), a(INK, 56f, y, 6f, 5f, 0f, 180f))

    val PICS: List<Pic> = listOf(
        Pic("Katze", 0x5B4B8A, listOf(
            p(0xF2A65A, 22f, 50f, 25f, 18f, 48f, 34f), p(0xF2A65A, 78f, 50f, 75f, 18f, 52f, 34f), o(0xF2A65A, 50f, 56f, 30f, 27f),
            p(0xFFD1D9, 45f, 60f, 55f, 60f, 50f, 65f)
        ) + eyes(52f) + smile(66f)),
        Pic("Hund", 0x2F6F8F, listOf(
            o(0xC98F5A, 50f, 54f, 28f, 30f), o(0x7A4E2B, 23f, 50f, 9f, 21f), o(0x7A4E2B, 77f, 50f, 9f, 21f),
            o(0xF3DFC4, 50f, 68f, 16f, 13f), o(INK, 50f, 61f, 6f, 4.5f)
        ) + eyes(47f) + smile(69f)),
        Pic("Fuchs", 0x1F6F5C, listOf(
            p(0xE8703A, 18f, 20f, 46f, 36f, 26f, 58f), p(0xE8703A, 82f, 20f, 54f, 36f, 74f, 58f), p(0xE8703A, 20f, 42f, 80f, 42f, 50f, 86f),
            o(0xE8703A, 50f, 44f, 29f, 16f), p(WHITE, 24f, 50f, 46f, 58f, 50f, 84f), p(WHITE, 76f, 50f, 54f, 58f, 50f, 84f), o(INK, 50f, 82f, 5f, 4f)
        ) + eyes(48f, 13f, 4f)),
        Pic("Panda", 0x6BAA5B, listOf(
            o(INK, 26f, 30f, 11f), o(INK, 74f, 30f, 11f), o(WHITE, 50f, 54f, 32f, 29f), o(INK, 37f, 52f, 9f, 10f), o(INK, 63f, 52f, 9f, 10f),
            o(WHITE, 38f, 51f, 3.5f), o(WHITE, 62f, 51f, 3.5f), o(INK, 50f, 63f, 5f, 3.5f)
        ) + smile(68f)),
        Pic("Bär", 0xC98A2B, listOf(
            o(0x6E4427, 27f, 31f, 11f), o(0x6E4427, 73f, 31f, 11f), o(0x8A5732, 50f, 55f, 31f, 29f), o(0xE4C19A, 50f, 67f, 15f, 12f), o(INK, 50f, 61f, 6f, 4f)
        ) + eyes(49f) + smile(67f)),
        Pic("Eule", 0x3B3F73, listOf(
            p(0x8C6A4A, 24f, 20f, 44f, 34f, 24f, 46f), p(0x8C6A4A, 76f, 20f, 56f, 34f, 76f, 46f), o(0x8C6A4A, 50f, 56f, 29f, 30f),
            o(WHITE, 37f, 48f, 13f), o(WHITE, 63f, 48f, 13f), o(INK, 38f, 48f, 6f), o(INK, 62f, 48f, 6f), p(0xF5B841, 44f, 56f, 56f, 56f, 50f, 67f)
        )),
        Pic("Frosch", 0x8A3E6B, listOf(
            o(0x62B34A, 32f, 34f, 13f), o(0x62B34A, 68f, 34f, 13f), o(0x62B34A, 50f, 58f, 33f, 25f), o(WHITE, 32f, 34f, 8f), o(WHITE, 68f, 34f, 8f),
            o(INK, 32f, 34f, 4f), o(INK, 68f, 34f, 4f), a(INK, 50f, 56f, 18f, 13f, 10f, 160f)
        )),
        Pic("Pinguin", 0x4FA3C7, listOf(
            o(INK, 50f, 54f, 30f, 32f), o(WHITE, 39f, 50f, 12f, 14f), o(WHITE, 61f, 50f, 12f, 14f), o(WHITE, 50f, 68f, 20f, 15f), p(0xF5A623, 42f, 57f, 58f, 57f, 50f, 67f)
        ) + eyes(49f, 10f)),
        Pic("Roboter", 0x7A4BC2, listOf(
            p(0xC9D3DF, 48.5f, 14f, 51.5f, 14f, 51.5f, 30f, 48.5f, 30f), o(0xFF6B6B, 50f, 15f, 5f), p(0xC9D3DF, 24f, 30f, 76f, 30f, 76f, 78f, 24f, 78f),
            p(0x9AA7B8, 17f, 46f, 24f, 46f, 24f, 62f, 17f, 62f), p(0x9AA7B8, 76f, 46f, 83f, 46f, 83f, 62f, 76f, 62f),
            o(0x2BD4C0, 38f, 48f, 7f), o(0x2BD4C0, 62f, 48f, 7f), p(INK, 36f, 64f, 64f, 64f, 64f, 70f, 36f, 70f)
        )),
        Pic("Gespenst", 0x34495E, listOf(
            o(WHITE, 50f, 46f, 27f, 28f), p(WHITE, 23f, 46f, 77f, 46f, 77f, 84f, 68f, 75f, 59f, 84f, 50f, 75f, 41f, 84f, 32f, 75f, 23f, 84f), o(INK, 50f, 58f, 5f, 6f)
        ) + eyes(45f, 11f, 5f)),
        Pic("Außerirdischer", 0x1E2A5A, listOf(
            o(0x8FE36B, 50f, 45f, 29f, 27f), p(0x8FE36B, 24f, 56f, 76f, 56f, 56f, 84f, 44f, 84f), o(INK, 38f, 50f, 8f, 11f), o(INK, 62f, 50f, 8f, 11f),
            o(WHITE, 40f, 46f, 2.5f), o(WHITE, 64f, 46f, 2.5f), a(INK, 50f, 68f, 6f, 5f, 0f, 180f)
        )),
        Pic("Rakete", 0xB23A48, listOf(
            p(0xF5B841, 42f, 74f, 58f, 74f, 50f, 93f), p(0x3D7BFF, 36f, 54f, 24f, 78f, 40f, 72f), p(0x3D7BFF, 64f, 54f, 76f, 78f, 60f, 72f),
            o(WHITE, 50f, 46f, 15f, 32f), o(0x3D7BFF, 50f, 40f, 7f), o(0xBFE3FF, 50f, 40f, 4.5f)
        ))
    )

    /** The stored number, [NONE] when this version does not know it. */
    fun valid(stored: Int): Int = if (stored in 1..PICS.size) stored else NONE

    fun pic(stored: Int): Pic? = PICS.getOrNull(valid(stored) - 1)
}
