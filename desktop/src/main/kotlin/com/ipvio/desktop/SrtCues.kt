package com.ipvio.desktop

/**
 * Reads the lines of an SRT (or WebVTT) subtitle file, and finds the line for a moment of the film. The Windows app shows the
 * Bulgarian text itself under the picture with this (libVLC kept attaching the file as a track but drew nothing for some films).
 */
object SrtCues {
    class Cue(val startMs: Long, val endMs: Long, val text: String)

    private val TIME = Regex("""(\d{1,2}):(\d{2}):(\d{2})[,.](\d{1,3})\s*-->\s*(\d{1,2}):(\d{2}):(\d{2})[,.](\d{1,3})""")
    private val TAGS = Regex("""<[^>]*>|\{\\[^}]*}""")

    private fun ms(h: String, m: String, s: String, f: String) =
        h.toLong() * 3_600_000 + m.toLong() * 60_000 + s.toLong() * 1000 + f.padEnd(3, '0').take(3).toLong()

    fun parse(raw: String): List<Cue> {
        val out = ArrayList<Cue>()
        for (block in raw.removePrefix("\uFEFF").split(Regex("""\r?\n\s*\r?\n"""))) {
            val lines = block.lines()
            val i = lines.indexOfFirst { TIME.containsMatchIn(it) }
            if (i < 0) continue
            val m = TIME.find(lines[i])!!.groupValues
            val text = lines.drop(i + 1).joinToString("\n") { it.replace(TAGS, "").trim() }.trim()
            if (text.isEmpty()) continue
            out.add(Cue(ms(m[1], m[2], m[3], m[4]), ms(m[5], m[6], m[7], m[8]), text))
        }
        return out.sortedBy { it.startMs }
    }

    /** The text to show at [timeMs] (the film's time minus the subtitle delay); empty when no line is on. */
    fun at(cues: List<Cue>, timeMs: Long): String {
        if (cues.isEmpty() || timeMs < 0) return ""
        var lo = 0
        var hi = cues.size - 1
        var best = -1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if (cues[mid].startMs <= timeMs) { best = mid; lo = mid + 1 } else hi = mid - 1
        }
        // lines can overlap: look a few back for one that is still on
        var k = best
        while (k >= 0 && k > best - 4) {
            if (timeMs < cues[k].endMs) return cues[k].text
            k--
        }
        return ""
    }
}
