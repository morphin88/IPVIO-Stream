package com.ipvio.stream

// T-365: the progress notes (with time left, and the wait before the search goes on) of the portal's own search next to the search hit count (SearchScreen, StalkerFindLogic.PROGRESS_NOTE, PROGRESS_ETA_NOTE, WAIT_NOTE).
// Format: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it ¦ nl ¦ ar ¦ pl ¦ zh ¦ pt ¦ he ¦ uk.
// Written by the assistant; not yet checked by native speakers.

/** Registers the rows of DictT365. Called once at app start (see Lang.kt). */
fun loadT365Texts() {
    I18nCore.load(DictT365)
}

val DictT365 = """
Portal {0}/{1}¦Portal {0}/{1}¦Portal {0}/{1}¦Portal {0}/{1}¦Portal {0}/{1}¦Portal {0}/{1}¦Portal {0}/{1}¦Portail {0}/{1}¦Portale {0}/{1}¦Portaal {0}/{1}¦البوابة {0}/{1}¦Portal {0}/{1}¦门户 {0}/{1}¦Portal {0}/{1}¦פורטל {0}/{1}¦Портал {0}/{1}
Portal {0}/{1} · noch {2}¦Portal {0}/{1} · {2} left¦Portal {0}/{1} · {2} kaldı¦Portal {0}/{1} · još {2}¦Portal {0}/{1} · još {2}¦Portal {0}/{1} · još {2}¦Portal {0}/{1} · quedan {2}¦Portail {0}/{1} · encore {2}¦Portale {0}/{1} · ancora {2}¦Portaal {0}/{1} · nog {2}¦البوابة {0}/{1} · متبقٍ {2}¦Portal {0}/{1} · zostało {2}¦门户 {0}/{1} · 剩余 {2}¦Portal {0}/{1} · faltam {2}¦פורטל {0}/{1} · נותרו {2}¦Портал {0}/{1} · ще {2}
Portal-Suche geht weiter in {0}¦Portal search continues in {0}¦Portal araması {0} sonra sürer¦Pretraga portala nastavlja za {0}¦Pretraživanje portala nastavlja se za {0}¦Pretraga portala nastavlja za {0}¦La búsqueda en el portal sigue en {0}¦La recherche sur le portail reprend dans {0}¦La ricerca sul portale riprende tra {0}¦Zoeken op het portaal gaat verder over {0}¦يستأنف البحث في البوابة بعد {0}¦Wyszukiwanie w portalu wznowi się za {0}¦门户搜索将在 {0} 后继续¦A pesquisa no portal continua em {0}¦החיפוש בפורטל ימשיך בעוד {0}¦Пошук на порталі продовжиться через {0}
"""
