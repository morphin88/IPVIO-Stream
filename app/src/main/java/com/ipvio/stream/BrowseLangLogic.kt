package com.ipvio.stream

/** T-553: the language choices of an open title list (Movies, Series). No Android imports. */
object BrowseLangLogic {
    /**
     * The choices counted before for the same titles still hold. Not when they were counted without the language index
     * ([countedWithIndex]) and it is there now ([indexReady]): then languages of versions the list does not show are missing.
     * An index that went away again (a reload) never takes choices away.
     */
    fun keepChoices(countedWithIndex: Boolean, indexReady: Boolean): Boolean = countedWithIndex || !indexReady
}
