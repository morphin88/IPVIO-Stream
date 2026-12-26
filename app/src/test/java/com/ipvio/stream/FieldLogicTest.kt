package com.ipvio.stream

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** T-460: input fields are recognisable on every background, also on "OLED black". */
class FieldLogicTest {
    private fun half(rgb: Int): Int = (rgb shr 1) and 0x7F7F7F

    @Test fun edgeStandsOutOnEveryBackground() = Look.BGS.forEach { b ->
        // A field is sunken on a page or panel and a surface in a window (Field in Ui.kt)
        val well = half(b.bg)
        for (fill in listOf(well, b.surf)) for (around in listOf(b.bg, b.surf, well)) {
            // Either the line or the fill itself sets the field apart
            val c = maxOf(ThemeMath.contrast(FieldLogic.edgeOn(fill), around), ThemeMath.contrast(fill, around))
            assertTrue("${b.name}: edge on ${Integer.toHexString(fill)} against ${Integer.toHexString(around)} = $c", c >= FieldLogic.MIN_CONTRAST)
        }
    }

    @Test fun fieldAndSearchButtonsDrawTheEdgeAtRest() {
        for (f in listOf("Ui.kt", "Header.kt", "CategoriesScreen.kt")) {
            val src = File("src/main/java/com/ipvio/stream/$f").readText()
            assertTrue(f, src.contains("else DS.FieldEdge"))
        }
    }
}

/** T-460: channel cards that are too narrow for a name beside the logo stack it. */
class StackedChannelNameTest {
    private val k = 960f / Design.WIDTH   // TV

    @Test fun narrowCardsStackTheName() {
        assertTrue(CardSizeLogic.stacksChannelName(112f, k))    // "Compact": eight cards in a row
        assertTrue(!CardSizeLogic.stacksChannelName(141f, k))   // the default size keeps logo and name side by side
        assertTrue(!CardSizeLogic.stacksChannelName(170f, k))
    }
}
