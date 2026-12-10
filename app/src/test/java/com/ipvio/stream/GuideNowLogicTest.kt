package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

class GuideNowLogicTest {
    private val cats = listOf(listOf("a", "b"), listOf("c", "d"), listOf("a", "d"))

    @Test fun keepsTheCategoryThatHoldsTheChannel() = assertEquals(1, GuideNowLogic.categoryFor(cats, 1, "d"))
    @Test fun movesToTheFirstCategoryWithTheChannel() = assertEquals(0, GuideNowLogic.categoryFor(cats, 1, "a"))
    @Test fun keepsTheCategoryWhenNoneHoldsTheChannel() = assertEquals(1, GuideNowLogic.categoryFor(cats, 1, "x"))
    @Test fun emptyCategoryListKeepsTheIndex() = assertEquals(0, GuideNowLogic.categoryFor(emptyList(), 0, "a"))
}
