package com.ipvio.stream

import org.json.JSONException
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.io.InputStream

/** T-558: a backup is checked completely before it is written; old backups still restore; all or nothing is written. */
class BackupCheckLogicTest {
    private val dir = listOf("src/main/java/com/ipvio/stream", "app/src/main/java/com/ipvio/stream")
        .map(::File).first { it.isDirectory }

    /** The same rule as `Backup.known`, with the list of `Backup.kt`. */
    private val names: List<String> = File(dir, "Backup.kt").readText()
        .substringAfter("private val NAMES = listOf(").substringBefore("\n    )")
        .let { b -> Regex("\"(ipvio_\\w+)\"").findAll(b).map { it.groupValues[1] }.toList() }
    private val all = SyncLogic.Category.values().toSet()

    private fun known(n: String) = n == "ipvio_profiles" || SyncLogic.baseName(n) in names

    /** What `Backup.restoreText` writes for this backup text; an exception = refused before the first write. */
    private fun restored(text: String, chosen: Set<SyncLogic.Category> = all): Map<String, Map<String, Any>> =
        BackupCheckLogic.read(JSONObject(text).getJSONObject("files")) { known(it) && SyncLogic.shouldRestore(it, chosen) }

    // ---- Backups of earlier versions ----

    /** Version 1.0: 15 files, three profiles in the list, no device info. */
    @Test fun backupOfVersion1_0() {
        val r = restored(
            """{"v":1,"at":1760000000000,"files":{
              "ipvio_profiles":{"ids":["s","0,1"],"name_0":["s","Main"],"name_1":["s","Kids"],"active":["i",0],"ask":["b",true]},
              "ipvio_general":{"lang":["s","en"],"start_tab":["i",2],"last_refresh":["l",1760000000000],"font":["i",3],"auto_start":["b",true]},
              "ipvio_settings":{"grid_cols":["i",6],"audio_lang":["s","de"],"auto_next":["b",false]},
              "ipvio_lib":{"favs":["s","a\nb"],"watch":["s",""]},
              "ipvio_hist_p1":{"ids":["s","x\ny"]},
              "ipvio_watch":{"e":["s","[{\"i\":\"m\",\"t\":\"T\",\"u\":\"\",\"p\":5,\"d\":9,\"ts\":7}]"]},
              "ipvio_eprog":{"series":["s","1759000000000|1:60\/60"]},
              "ipvio_guide":{"zoom":["i",1],"past":["b",true]},"ipvio_chlists":{"l":["s","[]"],"lead":["i",5]}}}"""
        )
        assertEquals(9, r.size)
        assertEquals(mapOf("ids" to "0,1", "name_0" to "Main", "name_1" to "Kids", "active" to 0, "ask" to true), r["ipvio_profiles"])
        assertEquals(mapOf("lang" to "en", "start_tab" to 2, "last_refresh" to 1760000000000L, "font" to 3, "auto_start" to true), r["ipvio_general"])
        assertEquals("a\nb", r.getValue("ipvio_lib")["favs"])
        assertEquals("x\ny", r.getValue("ipvio_hist_p1")["ids"])
        assertEquals("1759000000000|1:60/60", r.getValue("ipvio_eprog")["series"])
    }

    /** Versions 1.1 to 1.5.8 also wrote the update state and the parental PIN; both stay on the device. */
    @Test fun backupWithTheUpdateStateAndThePin() {
        val r = restored(
            """{"v":1,"at":1,"files":{"ipvio_upd":{"auto":["b",true]},"ipvio_general":{"parental_hash":["s","h"],"parental_salt":["s","s"],
              "parental_hide":["b",true],"device_perf":["i",1]},"ipvio_mobile":{"landscape":["b",true]},"ipvio_livetv":{"mb":["i",512]}},
              "playlists":[{"name":"TV","url":"http://host.example/list.m3u"}]}"""
        )
        assertEquals(setOf("ipvio_general", "ipvio_mobile", "ipvio_livetv"), r.keys)
        assertEquals(1, r.getValue("ipvio_general")["device_perf"])
        assertTrue(SyncLogic.deviceOnlyKey("ipvio_general", "parental_hash"))
    }

    /** Format 2 (Google Drive) of 1.4.2 and later; only the chosen part is written. */
    @Test fun driveBackupWithOneChosenPart() {
        val text = """{"v":2,"at":1,"device":{"id":"d","name":"TV"},"app":"1.4.2","files":{"ipvio_lib":{"favs":["s","a"]},
              "ipvio_hist":{"ids":["s","h"]},"ipvio_newep_p2":{"known":["s","k"]},"ipvio_dual":{"split":["i",50],"audio":["b",true]}},
              "secure":{"kdf":"pbkdf2-sha256"}}"""
        assertEquals(setOf("ipvio_lib", "ipvio_hist", "ipvio_newep_p2", "ipvio_dual"), restored(text).keys)
        assertEquals(setOf("ipvio_hist", "ipvio_newep_p2"), restored(text, setOf(SyncLogic.Category.HISTORY)).keys)
    }

    /** Every type the export writes comes back as it was, also a value of a type that a later version adds. */
    @Test fun everyTypeIsRead_unknownTypesAreLeftOut() {
        val r = restored("""{"files":{"ipvio_boomer":{"on":["b",true],"size":["i",2],"custom":["s",""],"new":["x",{"a":1}]},
              "ipvio_importedlists":{"MDBList|@sync":["l",12],"Trakt|watched":["s","a"]}}}""")
        assertEquals(mapOf("on" to true, "size" to 2, "custom" to ""), r["ipvio_boomer"])
        assertEquals(mapOf("MDBList|@sync" to 12L, "Trakt|watched" to "a"), r["ipvio_importedlists"])
    }

    @Test fun anEmptyFileIsRestoredAsEmpty() {
        assertEquals(mapOf("ipvio_lib" to emptyMap<String, Any>()), restored("""{"files":{"ipvio_lib":{}}}"""))
    }

    // ---- Damaged backups ----

    @Test fun oneDamagedValueRefusesTheWholeBackup() {
        val good = """"ipvio_lib":{"favs":["s","a"]}"""
        for (bad in listOf(
            """"ipvio_hist":{"ids":"text"}""", """"ipvio_hist":{"ids":["s"]}""", """"ipvio_hist":{"ids":[]}""", """"ipvio_hist":5""",
            """"ipvio_cat":{"cat_sort":["i","x"]}""", """"ipvio_cat":{"list":["b","maybe"]}""", """"ipvio_hist":{"ids":["t","a"]}"""
        )) assertThrows(bad, JSONException::class.java) { restored("""{"files":{$good,$bad}}""") }
        // A damaged part that is not restored does not matter
        assertEquals(setOf("ipvio_lib"), restored("""{"files":{$good,"ipvio_hist":5}}""", setOf(SyncLogic.Category.FAVORITES)).keys)
    }

    /** The first of these values stopped the app at every start before (`Profiles.init` reads a number). */
    @Test fun aValueOfTheWrongTypeIsLeftOut() {
        val r = restored("""{"files":{"ipvio_profiles":{"active":["s","0"],"ids":["i",0],"name_0":["b",true],"ask":["b",false]},
              "ipvio_general_p2":{"last_refresh":["i",5],"lang":["i",1],"fit_x":["l",3],"hero_sec":["i",9]},
              "ipvio_eprog":{"series":["i",4],"other":["s","5|x"]}}}""")
        assertEquals(mapOf("ask" to false), r["ipvio_profiles"])
        assertEquals(mapOf("hero_sec" to 9), r["ipvio_general_p2"])
        assertEquals(mapOf("other" to "5|x"), r["ipvio_eprog"])
    }

    @Test fun onlyKnownFileNamesAreWritten() {
        val ok = listOf("ipvio_profiles", "ipvio_lib", "ipvio_lib_p1", "ipvio_lib_p14", "ipvio_discover_p2")
        val bad = listOf(
            "ipvio_lib_p1/x", "ipvio_lib_p../../shared_prefs/ipvio_keys", "ipvio_lib_p", "ipvio_lib_px", "ipvio_lib_p1_p", "ipvio_lib_p-1",
            "ipvio_profiles_p1", "ipvio_keys", "ipvio_trakt", "ipvio_livesync", "ipvio_drive", "ipvio_lib_p1\n", "other", ""
        )
        val files = JSONObject()
        for (n in ok + bad) files.put(n, JSONObject())
        assertEquals(ok.toSet(), restored(JSONObject().put("files", files).toString()).keys)
    }

    // ---- The list of types ----

    /** Preference files of other parts of the app that are read in the same source file; not part of a backup. */
    private val elsewhere = mapOf(
        "Playback.kt" to setOf("quality", "fallback", "probe", "tunneling", "retry_level", "live_fallback", "home_preview", "fps_always", "sound_mode", "learned_cap", "fails_4k", "_hide", "_retry_at", "_retry_on", "keep_frame", "pip_home", "read_ahead"),
        "Epg.kt" to setOf("own_first", "guide_logos"),
        "LiveSync.kt" to setOf("auto", "auto_fav", "auto_hist"),
    )

    /** A key that is read as a number or a switch, but is missing in the list, would be left out of every restore. */
    @Test fun everyKeyThatIsNotTextIsInTheList() {
        val call = Regex("""\.(?:get|put)(Int|Long|Boolean|Float|StringSet)\(([^,()\n]+),""")
        val constant = Regex("""const val (\w+)(?:: String)? = "([^"]+)"""")
        val consts = listOf("DiscoverPrefsLogic.kt", "SmartCatPrefsLogic.kt", "StyleLogic.kt", "KeepAwakeDefaultLogic.kt", "TrailerDefaultLogic.kt")
            .associateWith { f -> constant.findAll(File(dir, f).readText()).associate { it.groupValues[1] to it.groupValues[2] } }
        val files = names.filter { SyncLogic.travels(it) } + "ipvio_profiles"
        var checked = 0
        val missing = ArrayList<String>()
        for (f in dir.listFiles { f -> f.name.endsWith(".kt") }!!) {
            if (f.name in setOf("Backup.kt", "BackupCheckLogic.kt")) continue
            val s = f.readText()
            val own = files.filter { "\"$it\"" in s }.toMutableList()
            if (f.name == "DiscoverStore.kt") own += DiscoverPrefsLogic.FILE
            if (f.name == "SmartCatSettings.kt") own += SmartCatPrefsLogic.FILE
            if (f.name == "Kids.kt") own += SmartCatPrefsLogic.FILE   // T-688: the settings of a Kids profile
            if (own.isEmpty()) continue
            val local = constant.findAll(s).associate { it.groupValues[1] to it.groupValues[2] }
            for (m in call.findAll(s)) {
                val type = when (m.groupValues[1]) { "Int" -> "i"; "Long" -> "l"; "Boolean" -> "b"; else -> "?" }
                val raw = m.groupValues[2].trim()
                val keys = when {
                    raw == "\"m_\$a\"" || raw == "\"m_\$area\"" -> listOf("m_live", "m_movie", "m_series")
                    raw.startsWith("\"") -> listOf(raw.trim('"'))
                    // The parental keys kept by "Reset all" and the switches of the two settings objects, listed one by one above
                    raw == "k" && f.name == "General.kt" -> continue
                    raw == "key" && f.name in setOf("DiscoverStore.kt", "SmartCatSettings.kt") -> continue
                    '.' in raw -> {
                        val (o, n) = raw.split('.')
                        val src = when { o != "L" -> "$o.kt"; f.name == "DiscoverStore.kt" -> "DiscoverPrefsLogic.kt"; else -> "SmartCatPrefsLogic.kt" }
                        listOf(consts[src]?.get(n) ?: raw)
                    }
                    else -> listOf(local[raw] ?: raw)
                }
                for (k in keys) {
                    if (k in elsewhere[f.name].orEmpty()) continue
                    checked++
                    if (own.none { BackupCheckLogic.typeOf(it, k) == type }) missing += "${f.name}: $k ($type)"
                }
            }
        }
        assertEquals(emptyList<String>(), missing.distinct())
        assertTrue("the search found only $checked reads and writes", checked > 250)
    }

    // ---- Writing ----

    @Test fun allStepsAreWritten() {
        val log = ArrayList<String>()
        val steps = listOf("a", "b", "c").map { n -> BackupCheckLogic.Step(undo = { log += "undo $n" }) { log.add("write $n") } }
        assertTrue(BackupCheckLogic.runAll(steps))
        assertEquals(listOf("write a", "write b", "write c"), log)
        assertTrue(BackupCheckLogic.runAll(emptyList()))
    }

    /** Full storage in the middle: the files written before get their old content back, the rest is not touched. */
    @Test fun aFailedWritePutsEverythingBack() {
        for (fail in listOf<() -> Boolean>({ false }, { error("storage") })) {
            val disk = linkedMapOf("a" to "old a", "b" to "old b", "c" to "old c")
            val steps = disk.toMap().map { (n, old) ->
                BackupCheckLogic.Step(undo = { disk[n] = old; if (n == "b") error("undo fails too") }) { disk[n] = "new"; if (n == "b") fail() else true }
            }
            assertFalse(BackupCheckLogic.runAll(steps))
            assertEquals(mapOf("a" to "old a", "b" to "old b", "c" to "old c"), disk)
        }
    }

    // ---- Reading a picked file ----

    @Test fun aLargeFileIsNotReadToTheEnd() {
        var given = 0L
        val endless = object : InputStream() {
            override fun read(): Int { given++; return 1 }
            override fun read(b: ByteArray, off: Int, len: Int): Int { given += len; return len }
        }
        assertNull(BackupCheckLogic.readLimited(endless))
        assertEquals(BackupCheckLogic.MAX_BYTES + 1L, given)
    }

    @Test fun aFileUpToTheLimitIsRead() {
        val b = ByteArray(200_000) { (it % 7).toByte() }
        assertArrayEquals(b, BackupCheckLogic.readLimited(b.inputStream(), b.size))
        assertNull(BackupCheckLogic.readLimited(b.inputStream(), b.size - 1))
        assertEquals(0, BackupCheckLogic.readLimited(ByteArray(0).inputStream())!!.size)
    }
}
