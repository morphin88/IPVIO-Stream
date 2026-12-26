package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FavCardRowLogicTest {
    private val movies = List(10) { "m$it" }
    private val series = List(5) { "s$it" }

    @Test fun movedMovieGoesToTheFirstMovieRow() {
        // header, channel title, 2 channel rows, movie title, rows of 4
        assertEquals(5, FavCardRowLogic.scrollTo(2, movies, series, 4, "m0", emptyList()))
        assertEquals(7, FavCardRowLogic.scrollTo(2, movies, series, 4, "m9", emptyList()))
    }

    @Test fun seriesComeAfterTheMovieRows() {
        assertEquals(9, FavCardRowLogic.scrollTo(2, movies, series, 4, "s0", emptyList()))
        assertEquals(2, FavCardRowLogic.scrollTo(0, emptyList(), series, 4, "s3", emptyList()))
    }

    @Test fun visibleRowOrUnknownCardNeedsNoScroll() {
        assertNull(FavCardRowLogic.scrollTo(0, movies, series, 4, "m0", listOf(1, 2)))
        assertNull(FavCardRowLogic.scrollTo(0, movies, series, 4, "channel", emptyList()))
        assertNull(FavCardRowLogic.scrollTo(0, movies, series, 4, null, emptyList()))
    }
}
