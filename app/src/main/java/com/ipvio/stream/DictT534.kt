package com.ipvio.stream

// T-534: a kept place under one minute (ResumeTextLogic).
// Format: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it ¦ nl ¦ ar ¦ pl ¦ zh ¦ pt ¦ he ¦ uk.
// Written by the assistant; not yet checked by native speakers.

/** Registers the rows of DictT534. Called once at app start (see Lang.kt). */
fun loadT534Texts() {
    I18nCore.load(DictT534)
}

val DictT534 = """
bei {#0} Sek.¦at {#0} sec¦{#0}. saniyede¦na {#0} sek.¦na {#0} s¦na {#0} sek.¦en el seg. {#0}¦à {#0} s¦al secondo {#0}¦bij {#0} sec¦عند الثانية {#0}¦w {#0}. sek.¦第 {#0} 秒处¦aos {#0} s¦בשנייה {#0}¦на {#0} с
Fortsetzen · {#0} Sek.¦Resume · {#0} sec¦Devam et · {#0} sn¦Nastavi · {#0} sek.¦Nastavi · {#0} s¦Nastavi · {#0} sek.¦Continuar · {#0} s¦Reprendre · {#0} s¦Riprendi · {#0} s¦Hervatten · {#0} sec¦متابعة · {#0} ثانية¦Wznów · {#0} sek.¦续播 · {#0} 秒¦Continuar · {#0} s¦המשך · {#0} שנ'¦Продовжити · {#0} с
"""
