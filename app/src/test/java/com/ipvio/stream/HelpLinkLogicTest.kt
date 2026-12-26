package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-481: links of the help QR codes: right page and code, and never anything private. */
class HelpLinkLogicTest {
    private fun code(error: String) = HelpLinkLogic.forPlaylist(error)?.code

    @Test fun linkHasTopicCodeLanguageVersionAndDevice() {
        assertEquals(
            "https://emrodev.github.io/IPVIO-Stream/go/?t=channel-not-playing&e=403&l=de&v=1.6.0&d=AFTKA",
            HelpLinkLogic.url(HelpLinkLogic.Target(HelpLinkLogic.TOPIC_PLAYER, "403"), "de", "1.6.0", "AFTKA")
        )
    }

    @Test fun overviewLinkHasNoTopic() {
        assertEquals("https://emrodev.github.io/IPVIO-Stream/go/?l=en&v=1.6", HelpLinkLogic.url(HelpLinkLogic.ALL, "en", "1.6", ""))
    }

    @Test fun deviceNameIsShortenedAndEncoded() {
        val u = HelpLinkLogic.url(HelpLinkLogic.ALL, "en", "1.6", "BRAVIA 4K & more text than fits here")
        assertTrue(u, u.endsWith("&d=BRAVIA+4K+%26+more+text+th"))
    }

    @Test fun unknownCodeIsLeftOut() {
        val u = HelpLinkLogic.url(HelpLinkLogic.Target("add-playlist", "http://host/user/pass"), "en", "1.6", "X")
        assertFalse(u, u.contains("&e="))
        assertFalse(u, u.contains("user"))
    }

    @Test fun longestLinkFitsTheQrCode() {
        val u = HelpLinkLogic.url(HelpLinkLogic.Target(HelpLinkLogic.TOPIC_PLAYLIST, "timeout"), "de", "1.10.10-test", "ÄÄÄÄÄÄÄÄÄÄÄÄÄÄÄÄÄÄÄÄÄÄÄÄÄÄÄÄÄÄ")
        assertNotNull(u, QrCode.encode(u))
        val normal = HelpLinkLogic.url(HelpLinkLogic.Target(HelpLinkLogic.TOPIC_PLAYLIST, "timeout"), "de", "1.6.0", "BRAVIA 4K UR3")
        assertTrue("modules: " + QrCode.encode(normal)!!.size, QrCode.encode(normal)!!.size <= 49)
    }

    @Test fun everyHttpErrorOfThePlaylistKeepsItsNumber() {
        for (s in listOf(401, 403, 404, 429, 458, 509, 512, 500, 503, 418)) assertEquals(s.toString(), code(PlaylistLogic.httpError(s)))
    }

    @Test fun exceptionTextsOfThePlaylistHaveACode() {
        assertEquals("dns", code(PlaylistLogic.friendlyError(java.net.UnknownHostException("secret.host"))))
        assertEquals("timeout", code(PlaylistLogic.friendlyError(java.net.SocketTimeoutException())))
        assertEquals("timeout", code(PlaylistLogic.friendlyError(java.net.ConnectException())))
        assertEquals("tls", code(PlaylistLogic.friendlyError(javax.net.ssl.SSLPeerUnverifiedException("x"))))
        assertEquals("tls", code(PlaylistLogic.friendlyError(javax.net.ssl.SSLHandshakeException("x"))))
        assertEquals("memory", code(PlaylistLogic.friendlyError(OutOfMemoryError())))
        assertEquals("storage", code(PlaylistLogic.friendlyError(java.io.IOException("ENOSPC"))))
    }

    @Test fun lineNumbersInUnexpectedErrorsAreNoStatus() {
        assertEquals("", code("Laden fehlgeschlagen (IllegalStateException, XtreamApi.kt:1040)."))
        assertEquals("", code("Laden fehlgeschlagen (IllegalStateException, XtreamApi.kt:512)."))
        assertEquals("", code("Keine Sender in der Playlist gefunden."))
    }

    @Test fun inputErrorsLeadToTheAddGuide() {
        assertEquals(HelpLinkLogic.TOPIC_ADD, HelpLinkLogic.forPlaylist("Angaben unvollständig: Server, Benutzername und Passwort nötig.")?.topic)
    }

    @Test fun addScreenInputErrorsLeadToTheAddGuide() {
        for (e in listOf("Bitte eine gültige Adresse eingeben (beginnt mit http:// oder https://).", "Backup-Server ungültig: Adresse wie http://server.tld:8080 eingeben."))
            assertEquals(e, HelpLinkLogic.TOPIC_ADD, HelpLinkLogic.forPlaylist(e)?.topic)
    }

    @Test fun backupErrorsLeadToTheBackupGuide() {
        for (e in listOf(BackupFlowLogic.NO_PICKER, "Keine gültige Sicherung gefunden."))
            assertEquals(e, HelpLinkLogic.TOPIC_BACKUP, HelpLinkLogic.forPlaylist(e)?.topic)
    }

    @Test fun portalLoginErrorLeadsToThePortalAnswer() {
        assertEquals("portal", code("Das Portal hat die Anmeldung abgelehnt. Adresse und MAC-Adresse prüfen."))
    }

    @Test fun noHelpWithoutAnErrorOrAfterCancel() {
        assertNull(HelpLinkLogic.forPlaylist(null))
        assertNull(HelpLinkLogic.forPlaylist("Laden abgebrochen. Deine Angaben bleiben gespeichert."))
    }

    @Test fun playerCodesFollowTheErrorText() {
        assertEquals("tls", HelpLinkLogic.playerCode(2000, 0, tls = true, thirdParty = false))
        assertEquals("geo", HelpLinkLogic.playerCode(2004, 403, tls = false, thirdParty = true))
        assertEquals("403", HelpLinkLogic.playerCode(2004, 403, tls = false, thirdParty = false))
        assertEquals("458", HelpLinkLogic.playerCode(2004, 458, tls = false, thirdParty = false))
        assertEquals("timeout", HelpLinkLogic.playerCode(2001, 0, tls = false, thirdParty = false))
        assertEquals("format", HelpLinkLogic.playerCode(4003, 0, tls = false, thirdParty = false))
        assertEquals("", HelpLinkLogic.playerCode(1000, 0, tls = false, thirdParty = false))
    }

    @Test fun playerShowsHelpOnlyForTheFinalError() {
        val failed = "Final text" to "512"
        assertEquals(HelpLinkLogic.Target(HelpLinkLogic.TOPIC_PLAYER, "512"), HelpLinkLogic.forPlayer("Final text", failed))
        assertNull(HelpLinkLogic.forPlayer("Verbindung hängt – neuer Versuch (2)", failed))
        assertNull(HelpLinkLogic.forPlayer("Final text", null))
        assertEquals("format", HelpLinkLogic.forPlayer(PlayerLogic.MSG_FORMAT, null)?.code)
        assertEquals("portal", HelpLinkLogic.forPlayer("Das Portal hat keine Abspiel-Adresse geliefert. Später erneut versuchen.", null)?.code)
    }
}
