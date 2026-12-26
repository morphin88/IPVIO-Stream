package com.ipvio.stream

/**
 * T-590: the header tab that gets the cursor again when its page ("All movies", "Categories") closes. The mark belongs to the area it
 * was set in: when another area is shown (Home key, colour key, phone, tile), it is dropped, so a later visit starts in the content.
 * Pure logic, main thread only.
 */
class HeaderReturnLogic {
    var id: String? = null
    private var area = -1

    fun mark(id: String, area: Int) { this.id = id; this.area = area }

    fun areaShown(shown: Int) { if (shown != area) id = null }
}
