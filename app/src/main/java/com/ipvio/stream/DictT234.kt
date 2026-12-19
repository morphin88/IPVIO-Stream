package com.ipvio.stream

// T-234: Settings > Diagnostics, line "Bildschirm". The code appends the density value after "Dichte" (SettingsHub.kt,
// diagReportLines), so the older row "{0} × {1} dp · Dichte" (DictD and the language columns) no longer matches and the
// line stayed German. The words are the same as in that older row.
// Format: key¦English¦Turkish¦Bosnian¦Croatian¦Serbian¦Spanish¦French¦Italian. Dutch, Arabic, Polish, Chinese, Portuguese, Hebrew and Ukrainian: own columns below.
val DictT234 = """
{#0} × {#1} dp · Dichte {#2}¦{#0} × {#1} dp · density {#2}¦{#0} × {#1} dp · yoğunluk {#2}¦{#0} × {#1} dp · gustoća {#2}¦{#0} × {#1} dp · gustoća {#2}¦{#0} × {#1} dp · gustina {#2}¦{#0} × {#1} dp · densidad {#2}¦{#0} × {#1} dp · densité {#2}¦{#0} × {#1} dp · densità {#2}
"""

val DictT234Nl = """
{#0} × {#1} dp · Dichte {#2}¦{#0} × {#1} dp · dichtheid {#2}
"""

val DictT234Ar = """
{#0} × {#1} dp · Dichte {#2}¦{#0} × {#1} dp · الكثافة {#2}
"""

val DictT234Pl = """
{#0} × {#1} dp · Dichte {#2}¦{#0} × {#1} dp · gęstość {#2}
"""

val DictT234Zh = """
{#0} × {#1} dp · Dichte {#2}¦{#0} × {#1} dp · 密度 {#2}
"""

val DictT234Pt = """
{#0} × {#1} dp · Dichte {#2}¦{#0} × {#1} dp · densidade {#2}
"""

val DictT234He = """
{#0} × {#1} dp · Dichte {#2}¦{#0} × {#1} dp · צפיפות {#2}
"""

val DictT234Uk = """
{#0} × {#1} dp · Dichte {#2}¦{#0} × {#1} dp · щільність {#2}
"""
