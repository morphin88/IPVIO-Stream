package com.ipvio.stream

/** T-590: keeps the result for the last key (compared with `equals`), for a small value that many elements ask for. Thread safe. Pure logic. */
class LastValueLogic<K : Any, V : Any> {
    private class Entry<K, V>(val key: K, val value: V)

    @Volatile private var last: Entry<K, V>? = null

    fun get(key: K, build: () -> V): V {
        last?.let { if (it.key == key) return it.value }
        return build().also { last = Entry(key, it) }
    }
}
