package com.ipvio.stream

/**
 * T-474: the order of the button row on the movie and series page (full and inside the cinema view), in one place. The black
 * title buttons ([Slot.black], see DESIGN.md 3) stand together directly after "Play"; the blue ones follow. A slot that does
 * not apply to a title draws nothing. Pure Kotlin, covered by a JVM test.
 */
object DetailButtonLogic {
    enum class Slot(val black: Boolean) {
        PLAY(false),
        /** "My list" and "Favorite". */
        LIST_FAVORITE(true),
        WATCHED(true),
        /** "Stop trailer" / "Resume trailer" and "Trailer". */
        TRAILER(true),
        /** T-631: "Hide episode pictures" / "Show episode pictures" (series only). */
        EPISODE_PICTURES(true),
        FROM_START(false),
        EXTERN(false),
        DOWNLOAD(false),
        REMOVE_HISTORY(false),
        /** T-276h: "Categories" (smart categories by hand); drawn only while they are on. */
        CATEGORIES(false),
    }

    val ORDER: List<Slot> = Slot.entries
}
