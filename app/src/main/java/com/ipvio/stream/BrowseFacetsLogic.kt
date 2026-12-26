package com.ipvio.stream

import java.lang.ref.WeakReference
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * T-553: what the filter choices (genres, countries) of a title list were made from. The same again gives the same choices, so
 * they are not made again when the viewer comes back from a detail page. [req] = the request (same object), [inputs] = everything
 * else that decides, [db] = the open playlist database; held weakly, a reload opens a new one. No Android imports.
 */
class FacetsMade(private val req: Any, private val inputs: List<Any?>, db: Any?) {
    private val db = db?.let { WeakReference(it) }

    fun sameAs(o: FacetsMade): Boolean = req === o.req && inputs == o.inputs && db?.get() === o.db?.get()
}

/**
 * T-553: the slim metadata of every title ([MetaRepo]), with a counter that goes up when the genres or countries of a title
 * change: only these decide the filter choices of a title list. A new poster, rating or description does not count. The counter is
 * raised after the change, so a reader that takes it before its pass never keeps an older result. No lock, no allocation.
 */
class MetaMap : ConcurrentHashMap<String, Meta>() {
    private val count = AtomicInteger()
    val changes: Int get() = count.get()

    override fun put(key: String, value: Meta): Meta? {
        val old = super.put(key, value)
        if (old == null) { if (hasChoices(value)) count.incrementAndGet() } else if (!sameChoices(old, value)) count.incrementAndGet()
        return old
    }

    override fun remove(key: String): Meta? {
        val old = super.remove(key)
        if (old != null && hasChoices(old)) count.incrementAndGet()
        return old
    }

    private fun hasChoices(m: Meta) = m.genreIds.isNotEmpty() || m.countries.isNotEmpty()

    /** [Meta.lang] decides between "Anime" and "Animation" ([Genres.categoriesOf]). */
    private fun sameChoices(a: Meta, b: Meta) = a.lang == b.lang && sameList(a.genreIds, b.genreIds) && sameList(a.countries, b.countries)

    /** By index: `==` on lists makes iterators. */
    private fun sameList(a: List<Any>, b: List<Any>): Boolean {
        if (a === b) return true
        if (a.size != b.size) return false
        for (i in a.indices) if (a[i] != b[i]) return false
        return true
    }
}
