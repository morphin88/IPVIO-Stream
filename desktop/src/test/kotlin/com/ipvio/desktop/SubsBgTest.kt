package com.ipvio.desktop

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SubsBgTest {
    private val json = """{"titles":[
      {"id":"reacher","title":"Reacher","bg":"Ричър","year":2022,"type":"tv","releases":[
        {"season":4,"episode":1,"language":"bg","published":true,"demo":false,"downloads":99,"url":"api.php?action=download&id=567"},
        {"season":4,"episode":2,"language":"bg","published":true,"demo":false,"downloads":87,"url":"api.php?action=download&id=568"},
        {"season":4,"episode":2,"language":"bg","published":true,"demo":false,"downloads":200,"url":"api.php?action=download&id=900"},
        {"season":4,"episode":3,"language":"bg","published":false,"demo":false,"downloads":1,"url":"api.php?action=download&id=569"}]},
      {"id":"the-man-with-the-bag","title":"The Man with the Bag","bg":"Мъжът с чантата","year":2026,"type":"movie","releases":[
        {"season":0,"episode":0,"language":"bg","published":true,"demo":false,"downloads":5,"url":"api.php?action=download&id=1026"}]}
    ]}"""

    @Test fun `episode of a series is found by season and episode`() =
        assertEquals("https://subsbg.com/api.php?action=download&id=567", SubsBgLogic.find(json, listOf("Reacher"), null, 4, 1))

    @Test fun `the release with most downloads wins`() =
        assertEquals("https://subsbg.com/api.php?action=download&id=900", SubsBgLogic.find(json, listOf("reacher"), 2022, 4, 2))

    @Test fun `unpublished release is skipped`() = assertNull(SubsBgLogic.find(json, listOf("Reacher"), null, 4, 3))

    @Test fun `movie is found without the leading the and by its Bulgarian title`() {
        val want = "https://subsbg.com/api.php?action=download&id=1026"
        assertEquals(want, SubsBgLogic.find(json, listOf("Man with the Bag"), 2026, 0, 0))
        assertEquals(want, SubsBgLogic.find(json, listOf("Мъжът с чантата"), null, 0, 0))
    }

    @Test fun `a series title does not match a movie request and a far year is rejected`() {
        assertNull(SubsBgLogic.find(json, listOf("Reacher"), null, 0, 0))
        assertNull(SubsBgLogic.find(json, listOf("The Man with the Bag"), 2015, 0, 0))
    }

    @Test fun `broken json gives null`() = assertNull(SubsBgLogic.find("not json", listOf("x"), null, 0, 0))
}
