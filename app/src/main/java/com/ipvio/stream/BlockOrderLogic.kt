package com.ipvio.stream

/** T-276d: moving a block of the block builder ([BlockLayout]). Pure logic, covered by `BlockOrderLogicTest`. */
object BlockOrderLogic {
    /**
     * [order] after moving [id] one step ([delta] -1 or 1), or null when it cannot move. Entries that are not listed on the page
     * ([listed] false) are jumped over, so one key press is always one visible step. Places below [min] are fixed.
     */
    fun move(order: List<String>, id: String, delta: Int, min: Int, listed: (String) -> Boolean = { true }): List<String>? {
        val i = order.indexOf(id)
        if (i < min) return null
        var j = i + delta
        while (j in min..order.lastIndex && !listed(order[j])) j += delta
        if (j < min || j > order.lastIndex) return null
        return order.toMutableList().apply { removeAt(i); add(j, id) }
    }
}
