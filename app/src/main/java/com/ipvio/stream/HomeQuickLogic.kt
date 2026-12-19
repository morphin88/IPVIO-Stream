package com.ipvio.stream

/**
 * Quick menu of a title card on the Home screen (Menu key or long OK): labels and seen state. No Android imports,
 * so the JVM tests can cover it. The labels are existing UI strings (their translations already exist).
 */
object HomeQuickLogic {
    /** Favorite entry: the action the press does now. */
    fun favLabel(fav: Boolean): String = if (fav) "Aus Favoriten entfernen" else "Zu Favoriten hinzufügen"

    /** "My list" entry, same wording as the detail page. */
    fun listLabel(inList: Boolean): String = if (inList) "In Meiner Liste" else "Meine Liste"

    /** Seen entry: a movie is marked by its single key, a series is seen when all its episodes are. */
    fun seenLabel(isSeries: Boolean, seen: Boolean): String = when {
        isSeries -> if (seen) "Serie zurücksetzen" else "Serie gesehen"
        seen -> "Als ungesehen markieren"
        else -> "Als gesehen markieren"
    }

    /** True when there is at least one key and every key is marked done. */
    fun allSeen(keys: List<Long>, done: (Long) -> Boolean): Boolean = keys.isNotEmpty() && keys.all(done)
}
