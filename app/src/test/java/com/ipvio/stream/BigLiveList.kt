package com.ipvio.stream

/**
 * T-277 to T-283: a generated live list of the size of the ANR reports (56,632 channels; here 60,000), with sports,
 * movie, documentary, kids, news, music and adult categories, quality variants and plain channels. Test helper only.
 */
object BigLiveList {
    const val SIZE = 60_000

    private val groups = listOf(
        "DE| SPORT", "UK| Sky Sports", "FR| Films", "DE| Kino", "EN| Documentary", "DE| Kinder", "US| News",
        "DE| Nachrichten", "EN| Music", "XXX Adult", "DE| Allgemein", "TR| Ulusal", "IT| Generale", "ES| Deportes"
    )
    private val names = listOf(
        "Sky Sport Bundesliga", "DAZN 1", "Eurosport 2", "Cinema Action", "HBO", "Discovery", "Nat Geo", "Nick Jr", "Disney Channel",
        "CNN", "Tagesschau24", "MTV Hits", "Das Erste", "ZDF", "RTL", "ProSieben", "Hot Babes", "beIN Sports", "Arte", "Kabel Eins"
    )
    private val tags = listOf("", " HD", " FHD", " 4K", " SD")

    fun make(n: Int = SIZE): List<Item> = List(n) { i ->
        val g = groups[i % groups.size]
        val t = names[(i / groups.size) % names.size] + " " + (i / 280) + tags[i % tags.size]
        Item("c$i", Kind.LIVE, t, null, "http://example.invalid/$i.ts", null, g)
    }
}
