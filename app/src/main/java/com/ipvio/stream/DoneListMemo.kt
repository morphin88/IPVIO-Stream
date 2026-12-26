package com.ipvio.stream

/**
 * T-604: the decoded list of finished downloads, kept while the stored text is the same. The download list and the detail
 * page read it often; before, every read decoded the whole text again. No Android imports, covered by JVM tests.
 */
class DoneListMemo {
    private class Held(val text: String?, val list: List<DoneListLogic.Item>)

    @Volatile private var held: Held? = null

    fun decode(text: String?): List<DoneListLogic.Item> {
        held?.let { if (it.text == text) return it.list }
        val list = DoneListLogic.decode(text)
        held = Held(text, list)
        return list
    }
}
