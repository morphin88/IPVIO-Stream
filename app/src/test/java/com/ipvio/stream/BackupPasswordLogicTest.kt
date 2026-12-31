package com.ipvio.stream

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-668: a backup with playlists carries the logins only encrypted. */
class BackupPasswordLogicTest {
    private val encode: (ByteArray) -> String = { java.util.Base64.getEncoder().encodeToString(it) }
    private val decode: (String) -> ByteArray = { java.util.Base64.getDecoder().decode(it) }

    private fun backup(password: String): String {
        val playlists = JSONArray().put(JSONObject().put("name", "Home").put("url", "http://host.example/get.php?username=alice&password=topsecret"))
        return JSONObject().put("v", 1).put("files", JSONObject())
            .put("secure", BackupPasswordLogic.block(JSONObject().put("playlists", playlists), password, encode)).toString()
    }

    @Test fun theLoginsAreNotReadableInTheFile() {
        val text = backup("correct horse")
        assertFalse(text.contains("topsecret"))
        assertFalse(text.contains("alice"))
        assertFalse(text.contains("host.example"))
        assertTrue(BackupPasswordLogic.needsPassword(text))
    }

    @Test fun onlyTheRightPasswordOpensIt() {
        val text = backup("correct horse")
        assertTrue(BackupPasswordLogic.opens(text, "correct horse", decode))
        assertFalse(BackupPasswordLogic.opens(text, "wrong password", decode))
        assertFalse(BackupPasswordLogic.opens(text, null, decode))
    }

    @Test fun aBackupWithoutThePartAsksForNothing() {
        assertFalse(BackupPasswordLogic.needsPassword("{\"v\":1,\"files\":{},\"playlists\":[]}"))
        assertFalse(BackupPasswordLogic.needsPassword("not json"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun aShortPasswordWritesNothing() {
        backup("short")
    }

    @Test fun theNewPasswordIsTypedTwice() {
        assertEquals(BackupPasswordLogic.Check.TOO_SHORT, BackupPasswordLogic.check("1234567", "1234567"))
        assertEquals(BackupPasswordLogic.Check.DIFFERENT, BackupPasswordLogic.check("12345678", "12345679"))
        assertEquals(BackupPasswordLogic.Check.OK, BackupPasswordLogic.check("12345678", "12345678"))
    }
}
