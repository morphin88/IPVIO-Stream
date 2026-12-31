package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteLogicTest {
    @Test fun json_text_wird_maskiert() {
        assertEquals("\"a\\\"b\\\\c\\nd\"", RemoteLogic.q("a\"b\\c\nd"))
        assertEquals("\"\\u0001\"", RemoteLogic.q("\u0001"))
        assertEquals("\"Café – 4K\"", RemoteLogic.q("Café – 4K"))
    }

    @Test fun titel_und_folgen_als_json() {
        assertEquals("{\"id\":\"x1\",\"t\":\"Ein \\\"Film\\\"\",\"y\":2020,\"q\":\"4K\",\"g\":\"Kino\"}", RemoteLogic.item("x1", "Ein \"Film\"", 2020, "4K", "Kino"))
        assertEquals("{\"id\":\"x\",\"t\":\"T\",\"y\":0,\"q\":\"\",\"g\":\"\"}", RemoteLogic.item("x", "T", null, null, ""))
        assertEquals("[]", RemoteLogic.arr(emptyList()))
        assertEquals("[1,2]", RemoteLogic.arr(listOf("1", "2")))
        assertEquals("{\"s\":2,\"n\":5,\"t\":\"Titel\"}", RemoteLogic.episode(2, 5, "Titel"))
    }

    @Test fun zustand_und_uhr() {
        assertEquals("{\"a\":false,\"t\":\"\",\"pl\":false,\"pos\":0,\"dur\":0,\"live\":false}", RemoteLogic.state(false, "", false, 0, 0, false))
        assertEquals("1:05", RemoteLogic.clock(65))
        assertEquals("1:01:05", RemoteLogic.clock(3665))
        assertEquals("0:00", RemoteLogic.clock(-4))
        assertEquals(600, RemoteLogic.clampSkip(99999))
        assertEquals(-30, RemoteLogic.clampSkip(-30))
    }

    @Test fun seite_hat_alle_aufrufe_und_keine_ungeloesten_platzhalter() {
        for (li in listOf(0, 1, 2, 9)) {
            val p = RemoteLogic.page(li)
            assertTrue(p.startsWith("<!doctype html>"))
            for (a in listOf("'search'", "'cats'", "'channels'", "'eps'", "'play'", "'ctl'", "'state'")) assertTrue("$li $a", p.contains(a))
            assertFalse("Platzhalter offen", p.contains("\${"))
            // Never insert the provider's title as HTML
            assertFalse(p.contains("innerHTML=it") || p.contains("innerHTML=a"))
        }
        assertTrue(RemoteLogic.page(0).contains("Pause / Weiter"))
        assertTrue(RemoteLogic.page(1).contains("Pause / Play"))
        assertTrue(RemoteLogic.page(9).contains("lang=\"nl\""))
    }

    @Test fun page_sends_the_access_code_with_the_list_import() {
        for (li in listOf(0, 1, 9)) {
            assertTrue("$li", RemoteLogic.page(li).contains("'/listimport?name='+encodeURIComponent(x.name)+'&code='+encodeURIComponent(code)"))
        }
    }

    @Test fun page_asks_for_the_code_in_a_dialog_and_never_sends_a_request_without_one() {
        for (li in listOf(0, 1, 9)) {
            val p = RemoteLogic.page(li)
            assertTrue("$li", p.contains("function ask(wrong)"))
            assertTrue("$li", p.contains("return code?go():ask(false).then(go)"))
            assertTrue("$li", p.contains("return ask(true).then(go)"))
            assertTrue("$li", !p.contains("prompt(L.code)"))
        }
    }

    @Test fun item_carries_genres_countries_and_language_only_when_known() {
        assertEquals("{\"id\":\"x\",\"t\":\"T\",\"y\":0,\"q\":\"\",\"g\":\"\"}", RemoteLogic.item("x", "T", null, null, "", genres = emptyList(), lang = "de", langName = ""))
        assertEquals(
            "{\"id\":\"x\",\"t\":\"T\",\"y\":0,\"q\":\"\",\"g\":\"\",\"ge\":[\"Drama\",\"Action\"],\"co\":[\"US\"],\"lg\":\"de\",\"ln\":\"German\"}",
            RemoteLogic.item("x", "T", null, null, "", genres = listOf("Drama", "Action"), countries = listOf("US"), lang = "de", langName = "German")
        )
    }

    @Test fun page_has_the_sports_hub_button_and_search_filters() {
        for (li in listOf(0, 1, 9)) {
            val p = RemoteLogic.page(li)
            assertTrue("$li", p.contains("data-key=\"sport\""))
            assertTrue("$li", p.contains("function fBar(a)"))
            assertTrue("$li", p.contains("function fOk(it)"))
            assertTrue("$li", p.contains("F.ge&&") && p.contains("F.co&&") && p.contains("F.lg&&"))
        }
    }

    @Test fun classic_page_gets_the_bottom_bar_of_the_phone_page() {
        val html = RemoteLogic.withNav(1, "<html><head><style>b{}</style></head><body>x</body></html>")
        assertTrue(html.contains("<nav id=\"nav\">"))
        assertTrue(html.contains("data-p=\"r\""))
        assertTrue(html.contains("data-p=\"u\" aria-current=\"page\""))
        assertTrue(html.indexOf("<nav") < html.indexOf("</body>"))
        assertTrue(html.contains("Setup"))
    }

    @Test fun page_has_settings_and_sport_calls_issues_17_to_21() {
        for (li in listOf(0, 1, 9)) {
            val p = RemoteLogic.page(li)
            for (a in listOf("'pls'", "'vcats'", "'vmove'", "'vhide'", "'adultset'", "'setlang'", "'sport'", "'steams'", "'stfav'", "'spin'", "'swatch'", "data-p=\"u\"", "data-k=\"sp\""))
                assertTrue("$li $a", p.contains(a))
            // Issue 17: the list import is no longer a row under the Live TV categories
            assertFalse(p.contains("list.appendChild(row(L.imp,null,null,importList))"))
        }
    }

    // T-160: three tabs, remote keys, browsing and colour keys

    @Test fun page_has_three_tabs_and_keeps_the_existing_parts() {
        assertEquals(listOf("r", "s", "u"), RemoteLogic.TABS.map { it.first })
        assertEquals("s", RemoteLogic.DEFAULT_TAB)
        for (li in listOf(0, 1, 9)) {
            val p = RemoteLogic.page(li)
            for (a in listOf("<nav id=\"nav\">", "data-p=\"r\"", "data-p=\"s\"", "data-p=\"u\"", "id=\"tabs\"", "id=\"btns\"", "function settings()",
                "@media (prefers-color-scheme: light)", "'key'", "'browse'", "'info'", "'ckeys'", "data-key=\"up\"", "data-key=\"ok\"",
                "data-key=\"back\"", "data-key=\"playpause\"", "data-key=\"chup\"", "data-key=\"mute\"", "data-key=\"red\"", "data-key=\"blue\"",
                "data-key=\"live\"", "data-key=\"guide\"", "data-c=\"skip\"", "data-c=\"stop\"", "data-c=\"vol\""))
                assertTrue("$li $a", p.contains(a))
            // The gear moved into the Setup tab; no emoji or text arrows as icons
            assertFalse(p.contains("id=\"gear\""))
            for (g in listOf("&#9881;", "\u2605", "\u2606", "'< '")) assertFalse("$li $g", p.contains(g))
        }
        assertTrue(RemoteLogic.page(0).contains(">Einrichtung<"))
        assertTrue(RemoteLogic.page(1).contains(">Setup<"))
        assertTrue(RemoteLogic.page(1).contains(">Remote<"))
    }

    @Test fun item_json_adds_poster_and_rating_only_when_known() {
        assertEquals("{\"id\":\"x\",\"t\":\"T\",\"y\":0,\"q\":\"\",\"g\":\"\"}", RemoteLogic.item("x", "T", null, null, ""))
        assertEquals("{\"id\":\"x\",\"t\":\"T\",\"y\":2020,\"q\":\"\",\"g\":\"G\",\"p\":\"https://i/p.jpg\",\"r\":7.3}",
            RemoteLogic.item("x", "T", 2020, null, "G", "https://i/p.jpg", 7.25))
        // Rating 0 or missing and a blank poster are left out
        assertEquals(RemoteLogic.item("x", "T", null, null, ""), RemoteLogic.item("x", "T", null, null, "", " ", 0.0))
        assertEquals("8.0", RemoteLogic.oneDecimal(8.0))
    }

    @Test fun resume_json_adds_the_poster_as_img() {
        assertEquals("{\"id\":\"a\",\"t\":\"A\",\"k\":\"m\",\"s\":0,\"e\":0,\"p\":50}", RemoteLogic.resume("a", "A", "m", 0, 0, 50))
        assertEquals("{\"id\":\"a\",\"t\":\"A\",\"k\":\"m\",\"s\":0,\"e\":0,\"p\":50,\"img\":\"u\"}", RemoteLogic.resume("a", "A", "m", 0, 0, 50, "u"))
    }

    @Test fun browse_page_category_and_info_json() {
        assertEquals("{\"g\":\"Action \\\"HD\\\"\",\"n\":12}", RemoteLogic.cat("Action \"HD\"", 12))
        assertEquals("{\"i\":[1,2],\"n\":\"48\"}", RemoteLogic.page(listOf("1", "2"), "48"))
        assertEquals("{\"i\":[],\"n\":null}", RemoteLogic.page(emptyList(), null))
        val j = RemoteLogic.info("id1", "Film", "m", 2024, null, "b", "Text\nmore", 8.24, listOf("A", "B", "C", "D", "E"), 120, 150, 0, 0)
        assertEquals("{\"id\":\"id1\",\"t\":\"Film\",\"k\":\"m\",\"y\":2024,\"p\":\"\",\"b\":\"b\",\"o\":\"Text\\nmore\",\"r\":8.2," +
            "\"gn\":[\"A\",\"B\",\"C\",\"D\"],\"rt\":120,\"pc\":100,\"s\":0,\"e\":0}", j)
        assertTrue(RemoteLogic.info("i", "S", "s", 0, null, null, null, null, emptyList(), -5, 0, 2, 3).contains("\"r\":0,\"gn\":[],\"rt\":0,\"pc\":0,\"s\":2,\"e\":3}"))
    }

    @Test fun colour_keys_json_lists_press_and_hold_per_colour() {
        val j = RemoteLogic.colourKeys(listOf("last" to "", "none" to "", "ch:7" to "Das \"Erste\"", "none" to "", "none" to "", "none" to "", "cat:m|Kids" to "Kids", "cats:s" to ""))
        assertEquals("{\"red\":[{\"v\":\"last\",\"n\":\"\"},{\"v\":\"none\",\"n\":\"\"}],\"green\":[{\"v\":\"ch:7\",\"n\":\"Das \\\"Erste\\\"\"},{\"v\":\"none\",\"n\":\"\"}]," +
            "\"yellow\":[{\"v\":\"none\",\"n\":\"\"},{\"v\":\"none\",\"n\":\"\"}],\"blue\":[{\"v\":\"cat:m|Kids\",\"n\":\"Kids\"},{\"v\":\"cats:s\",\"n\":\"\"}]}", j)
        assertTrue(RemoteLogic.colourKeys(emptyList()).contains("\"red\":[{\"v\":\"none\",\"n\":\"\"},{\"v\":\"none\",\"n\":\"\"}]"))
    }

    @Test fun page_has_the_colour_key_setup_on_the_phone() {
        val p = RemoteLogic.page(1)
        for (a in listOf("'ckset'", "function ckView()", "function ckPick(slot)", "function ckChan(slot)", "function ckCat(slot)", "function unset(k,hold)", "[L.ckeys,ckView]"))
            assertTrue(a, p.contains(a))
        // "Search" is no colour key action any more; every simple action is offered
        assertTrue(ColourKeyLogic.Action.of("search") == null)
        for (a in ColourKeyLogic.SIMPLE) assertTrue(a.id, p.contains("'" + a.id + "'"))
        // T-714: sorted into groups
        for (g in ColourKeyLogic.GROUPS) assertTrue(g.en, p.contains("['" + g.en + "',['" + g.entries.first() + "'"))
    }

    @Test fun page_opens_the_assign_popup_on_a_plain_press_and_ignores_the_tap_that_opened_it() {
        val p = RemoteLogic.page(1)
        // a press before the bindings are loaded loads them first, then decides (assign popup or key)
        assertTrue(p.contains("function fireCol(k,hold){if(!CK){ckeys().then("))
        // the click that follows the tap must not close the popup it just opened
        assertTrue(p.contains("Date.now()-shAt>400"))
    }

    @Test fun page_shows_the_hold_function_under_every_colour_key() {
        val p = RemoteLogic.page(1)
        assertTrue(p.contains("L.hold+': '+(h||'–')"))
        // the now-playing card comes after the colour keys, directly before the skip buttons
        assertTrue(p.indexOf("class=\"ck\"") < p.indexOf("id=\"nowc\""))
        assertTrue(p.indexOf("id=\"nowc\"") < p.indexOf("id=\"btns\""))
    }

    @Test fun game_json() {
        val j = RemoteLogic.game("Bundesliga|1", "Bundesliga", "", "Bayern \"FC\"", "Dortmund", "2", "1", 1, "67'", 1700000000L, true, false, true)
        assertEquals("{\"k\":\"Bundesliga|1\",\"lg\":\"Bundesliga\",\"ti\":\"\",\"h\":\"Bayern \\\"FC\\\"\",\"a\":\"Dortmund\",\"hs\":\"2\",\"as\":\"1\"," +
            "\"st\":1,\"d\":\"67'\",\"t\":1700000000,\"w\":true,\"f\":false,\"p\":true}", j)
    }

    @Test fun setupTab_hasARowForTheApiKeys() {
        // T-219: Setup on the phone remote opens the keys form; T-655: with the code the page holds, so it is not asked again
        val p = RemoteLogic.page(1)
        assertTrue(p.contains("keys:'API keys'"))
        assertTrue(p.contains("f.action='/keys/open'"))
    }

    @Test
    fun filterAndTabButtonsAreAtLeast44pxHigh() {
        // T-324: touch targets of the remote page (tabs, category chips, small buttons, filter selects)
        val css = RemoteLogic.page(1)
        for (marker in listOf("#tabs button,.chips button,.sub button{flex:none;height:44px", ".chips button{height:44px", ".sb{height:44px", ".fb select,.fb .fx{flex:none;height:44px", ".back{display:inline-flex;align-items:center;gap:4px;height:44px"))
            assertEquals(marker, true, css.contains(marker))
    }
}
