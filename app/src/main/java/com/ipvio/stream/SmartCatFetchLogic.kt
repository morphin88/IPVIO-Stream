package com.ipvio.stream

/**
 * T-276c: how the TMDB lists of the smart categories are loaded: what an answer means and what happens next. Pure logic, no
 * Android imports, covered by `SmartCatFetchLogicTest`. [SmartCatFetch] runs it, the order of the pages is in [SmartCatLogic.next].
 */
object SmartCatFetchLogic {
    /** A title of a TMDB list with its genres. */
    data class Title(val id: Int, val genres: List<Int>)

    sealed interface Answer {
        data class Page(val totalPages: Int, val titles: List<Title>) : Answer
        /** No usable answer now (no connection, too many requests, server error): ask again later. */
        object Retry : Answer
        /** TMDB refused the key: every further request would fail as well. */
        object KeyRejected : Answer
        /** TMDB will not answer this address (e.g. 404): go on with the other lists. */
        object Never : Answer
    }

    /** T-276g: the answer to the question for the age ratings of one title. */
    sealed interface AgeAnswer {
        /** Ratings per country; empty = TMDB has none for this title (or does not know it). */
        data class Ratings(val byCountry: Map<String, String>) : AgeAnswer
        object Retry : AgeAnswer
        object KeyRejected : AgeAnswer
    }

    fun ageFailure(code: Int): AgeAnswer = when (failure(code)) {
        Answer.Retry -> AgeAnswer.Retry
        Answer.KeyRejected -> AgeAnswer.KeyRejected
        else -> AgeAnswer.Ratings(emptyMap())
    }

    fun failure(code: Int): Answer = when {
        ClassifierLogic.keyRejected(code) -> Answer.KeyRejected
        ClassifierLogic.transientStatus(code) || code in 200..299 -> Answer.Retry
        else -> Answer.Never
    }

    /** What the loader does after an answer. */
    sealed interface Act {
        /** Store the page. An empty [ids] is a real result. */
        data class Save(val totalPages: Int, val ids: List<Int>) : Act
        data class Wait(val ms: Long) : Act
        object SkipList : Act
        /** End the pass; the next start goes on with the same page. */
        object Stop : Act
    }

    /** [attempt]: how often this page was asked, from 1. The waits are the ones of the genre detection. */
    fun act(answer: Answer, rule: CollectionRules.Rule, attempt: Int): Act = when (answer) {
        is Answer.Page -> Act.Save(answer.totalPages, answer.titles.filter { CollectionRules.genresFit(rule, it.genres) }.map { it.id })
        Answer.Retry -> if (attempt >= ClassifierLogic.MAX_ATTEMPTS) Act.Stop else Act.Wait(ClassifierLogic.retryDelayMs(attempt))
        Answer.KeyRejected -> Act.Stop
        Answer.Never -> Act.SkipList
    }

    /** Fewest pages between two steps of [SmartCatFetch.version]; the time between them grows ([SmartCatRefreshLogic.Steps]). */
    const val PAGES_PER_STEP = 40

    /** Settings > Diagnostics (numbers only, never an address: it holds the key). */
    fun line(stage: String, pages: Int, skipped: Int, ms: Long): String =
        "Smart categories $stage: $pages pages loaded, $skipped lists skipped, ${ms / 1000} s"
}
