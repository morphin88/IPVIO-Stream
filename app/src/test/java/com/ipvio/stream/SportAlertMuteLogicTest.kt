package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SportAlertMuteLogicTest {

    private val none = emptySet<String>()

    @Test
    fun nothing_muted_means_alerts_are_shown() {
        assertFalse(SportAlertMuteLogic.isMuted("nba|1", "lakers", "celtics", none, none))
    }

    @Test
    fun muted_game_key_mutes_the_game() {
        assertTrue(SportAlertMuteLogic.isMuted("nba|1", "lakers", "celtics", setOf("nba|1"), none))
    }

    @Test
    fun other_game_stays_audible_when_one_game_is_muted() {
        assertFalse(SportAlertMuteLogic.isMuted("nba|2", "lakers", "celtics", setOf("nba|1"), none))
    }

    @Test
    fun muted_home_team_mutes_its_games() {
        assertTrue(SportAlertMuteLogic.isMuted("nba|3", "lakers", "celtics", none, setOf("lakers")))
    }

    @Test
    fun muted_away_team_mutes_its_games() {
        assertTrue(SportAlertMuteLogic.isMuted("nba|3", "lakers", "celtics", none, setOf("celtics")))
    }

    @Test
    fun unrelated_team_does_not_mute_the_game() {
        assertFalse(SportAlertMuteLogic.isMuted("nba|3", "lakers", "celtics", none, setOf("bulls")))
    }

    @Test
    fun missing_team_key_is_not_muted_by_a_team_entry() {
        assertFalse(SportAlertMuteLogic.isMuted("nba|4", null, null, none, setOf("lakers")))
    }

    @Test
    fun encode_then_decode_keeps_keys_and_labels() {
        val map = linkedMapOf("nba|1" to "Lakers – Celtics", "nfl|9" to "Jets – Bills")
        assertEquals(map, SportAlertMuteLogic.decode(SportAlertMuteLogic.encode(map)))
    }

    @Test
    fun decode_skips_broken_lines() {
        val raw = "nba|1\tLakers\n\nnoTab\n\tNoKey\nnfl|9\tJets"
        assertEquals(linkedMapOf("nba|1" to "Lakers", "nfl|9" to "Jets"), SportAlertMuteLogic.decode(raw))
    }

    @Test
    fun decode_of_empty_string_is_empty() {
        assertTrue(SportAlertMuteLogic.decode("").isEmpty())
    }
}
