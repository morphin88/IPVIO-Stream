package com.ipvio.stream

/**
 * T-552: the movies the Anime and Kids hub are made of while "show only in the hub" hides titles on Movies and Home.
 *
 * Same steps as the movie list of the page Movies (one entry per title, year and language, then [merge] over the
 * languages), but over every movie. The title key is therefore built from every movie as well: the key of the shown
 * movies does not know the hidden ones, and those are the titles the hubs show.
 *
 * Pure logic, no Android imports, covered by JVM tests (`HubMoviesLogicTest`).
 */
object HubMoviesLogic {
    fun <T> movies(
        every: List<T>, title: (T) -> String, year: (T) -> Int?, lang: (T) -> String,
        visible: (List<T>) -> List<T>, merge: (List<T>, (T) -> String) -> List<T>
    ): List<T> {
        val key = TitleYearLogic.keyFn(every, title, year)
        return merge(visible(PlaylistLogic.firstPerKey(every) { key(it) + "|" + lang(it) }), key)
    }
}
