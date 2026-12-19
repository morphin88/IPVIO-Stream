package com.ipvio.stream

/**
 * T-263 (R2): pure helpers for a calm root composition. No Android imports, covered by JVM tests.
 *
 * The root screen used to read the whole channel list while composing, so every list change recomposed the whole tree.
 * Now the list is read where it is needed (a screen that takes it as a parameter, a background effect, a click handler),
 * and what the root derives from the list is memoised by the identity of the list.
 */

/**
 * Remembers the result of [compute] for the last key and hands it out again while the same key object is asked for
 * (identity, not equality: a rebuilt list with equal content is a new key, as it was with `remember(list)` before).
 * Not thread safe on purpose: used from the main thread only.
 */
class IdentityMemo<K : Any, V>(private val compute: (K) -> V) {
    private var key: K? = null
    private var value: V? = null

    /** Number of times [compute] ran, for tests. */
    var computed: Int = 0
        private set

    @Suppress("UNCHECKED_CAST")
    fun get(k: K): V {
        if (key !== k) {
            value = compute(k)
            key = k
            computed++
        }
        return value as V
    }

    /** Drops the remembered key and result (frees the list it holds). */
    fun clear() { key = null; value = null }
}
