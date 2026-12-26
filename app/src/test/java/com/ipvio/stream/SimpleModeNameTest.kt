package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** T-493: the simple mode is called "Simple Mode"; the old nickname appears in no text a user can see. */
class SimpleModeNameTest {
    private val old = Regex("boomer|בומר|بومر|البوميرز|长辈模式|бумер", RegexOption.IGNORE_CASE)

    /** The invisible search words of the settings search may keep the old word, so people still find the page. */
    private val searchWords = "boomer senioren eltern großeltern große kacheln"

    private val source = File("src/main/java/com/ipvio/stream")

    @Test fun noDictionaryRowShowsTheOldName() {
        val dicts = source.listFiles { f -> f.name.startsWith("Dict") }!!
        assertTrue(dicts.size > 20)
        val hits = dicts.flatMap { f ->
            f.readLines().filter { '¦' in it && !it.startsWith("#") && !it.startsWith("//") && !it.startsWith(searchWords) && old.containsMatchIn(it) }
                .map { f.name + ": " + it.take(80) }
        }
        assertEquals(emptyList<String>(), hits)
    }

    @Test fun noStringInTheCodeShowsTheOldName() {
        // Stored names (preferences, backup, layout keys) keep it: they are identifiers without a space or capital letter
        val identifier = Regex("[a-z0-9_:]+")
        val literal = Regex("\"((?:[^\"\\\\]|\\\\.)*)\"")
        val hits = source.listFiles { f -> f.extension == "kt" && !f.name.startsWith("Dict") }!!.flatMap { f ->
            f.readLines().filterNot { it.trim().startsWith("*") || it.trim().startsWith("/") }.flatMap { line ->
                literal.findAll(line.substringBefore(" // ")).map { it.groupValues[1] }
                    .filter { old.containsMatchIn(it) && it != searchWords && !identifier.matches(it) }
                    // the start timing log names the two classes
                    .filter { it != "Boomer.init" && it != "HomeLayout+BoomerLayout" && !it.contains("boomerang") }
                    .map { f.name + ": " + it }
                    .toList()
            }
        }
        assertEquals(emptyList<String>(), hits)
    }

    @Test fun userGuidesUseTheNewName() {
        val guides = listOf("README.md", "docs/FAQ.md", "docs/HOW-TO.md", "docs/SETTINGS.md", "docs/FUNCTIONS.md", "docs/TROUBLESHOOTING.md")
        val hits = guides.flatMap { name ->
            File("../$name").readLines().filter { it.contains("boomer mode", ignoreCase = true) }.map { "$name: $it" }
        }
        assertEquals(emptyList<String>(), hits)
    }

    @Test fun englishNameOfTheTile() {
        I18nCore.load(DictT389)
        assertEquals("Simple Mode", I18nCore.translate("Einfacher Modus", I18nCore.CODES.indexOf("en")))
    }
}
