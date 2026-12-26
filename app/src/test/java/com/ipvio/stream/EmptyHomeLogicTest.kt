package com.ipvio.stream

import com.ipvio.stream.EmptyHomeLogic.Button.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-633: buttons of the start page without channels. */
class EmptyHomeLogicTest {
    private fun b(error: Boolean = false, hidden: Boolean = false, profiles: Int = 1, help: Boolean = false) = EmptyHomeLogic.buttons(error, hidden, profiles, help)

    @Test fun aBackupCanBeRestoredWithoutAPlaylist() = assertEquals(listOf(ADD, RESTORE), b())

    @Test fun profilesOnlyWhenThereIsAnotherOne() = assertEquals(listOf(ADD, RESTORE, PROFILE), b(profiles = 2))

    @Test fun afterALoadErrorRetryComesFirst() = assertEquals(listOf(RETRY, ADD, RESTORE, PROFILE, HELP), b(error = true, profiles = 3, help = true))

    @Test fun hiddenLanguagesNeedNoBackup() = assertEquals(listOf(SHOW_LANGUAGES, ADD, PROFILE), b(hidden = true, profiles = 2))

    @Test fun theMainButtonIsAlwaysTheFirstOne() {
        for (error in listOf(false, true)) for (hidden in listOf(false, true)) if (!(error && hidden))
            assertEquals(b(error, hidden, 2, true).first(), EmptyHomeLogic.main(error, hidden))
    }

    @Test fun theNewTextIsTranslated() {
        assertEquals(16, DictT633.trim().lines().single { it.startsWith("Profil wechseln¦") }.split("¦").onEach { assertTrue(it.isNotBlank()) }.size)
        loadT633Texts()
        assertEquals("Switch profile", I18nCore.translate("Profil wechseln", I18nCore.CODES.indexOf("en")))
    }
}
