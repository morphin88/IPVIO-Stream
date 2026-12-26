package com.ipvio.stream

/**
 * T-590: the playlists chosen per section, read once from storage and shared by the main thread and the background. A reader gets
 * either the complete stored choice or waits for it, never an empty one because another thread is just reading. The published map is
 * never changed; [set] replaces it. Pure logic.
 */
class SectionChoiceLogic(private val sections: IntRange) {
    @Volatile private var chosen: Map<Int, Set<Int>>? = null

    /** Choice of [section]; [read] gives the stored choice of a section and is only used the first time. */
    fun get(section: Int, read: (Int) -> Set<Int>): Set<Int> = (chosen ?: all(read))[section] ?: emptySet()

    @Synchronized
    fun set(section: Int, keys: Set<Int>, read: (Int) -> Set<Int>) { chosen = all(read) + (section to keys) }

    @Synchronized
    private fun all(read: (Int) -> Set<Int>): Map<Int, Set<Int>> = chosen ?: sections.associateWith(read).also { chosen = it }
}
