package com.ipvio.stream

/**
 * T-740: the app icons to choose from. Every icon is an entry (`activity-alias`) of the manifest with its own icon and TV banner;
 * exactly one of them is switched on. Android itself remembers which one, so there is no stored setting. Pure, covered by JVM tests.
 *
 * Never remove or rename an [Icon.alias]: a device that uses it would have no entry to start the app any more after the update.
 */
object AppIconLogic {
    /** [alias] = name of the manifest entry, [title] = German key. */
    data class Icon(val id: String, val alias: String, val title: String)

    /** The default keeps the name the start entry always had, so an update changes nothing on the home screen. */
    val DEFAULT = Icon("original", "MainActivity", "Original")
    val ALL: List<Icon> = listOf(
        DEFAULT,
        Icon("gold", "IconGold", "Gold"),
        Icon("platinum", "IconPlatinum", "Platin"),
        Icon("crimson", "IconCrimson", "Rot"),
        Icon("ice", "IconIce", "Eisblau"),
        Icon("light", "IconLight", "Weiß"),
        Icon("soft", "IconSoft", "Soft"),
        Icon("night", "IconNight", "Nacht")
    )

    fun byId(id: String): Icon = ALL.firstOrNull { it.id == id } ?: DEFAULT

    /** The icon in use. With two entries on (a switch that was cut off) the chosen one counts, not the default. */
    fun current(isOn: (Icon) -> Boolean): Icon = ALL.firstOrNull { it != DEFAULT && isOn(it) } ?: DEFAULT

    /** What to switch, in this order: the new entry goes on first, so the app is never without one. */
    fun steps(target: Icon): List<Pair<Icon, Boolean>> = listOf(target to true) + ALL.filter { it != target }.map { it to false }
}
