package com.ipvio.stream

// T-633: the start page without channels, and the list of the "Language" button.
// Format: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it ¦ nl ¦ ar ¦ pl ¦ zh ¦ pt ¦ he ¦ uk.
// Written by the assistant; not yet checked by native speakers.

/** Registers the rows of DictT633. Called once at app start (see Lang.kt). */
fun loadT633Texts() {
    I18nCore.load(DictT633)
}

val DictT633 = """
Profil wechseln¦Switch profile¦Profil değiştir¦Promijeni profil¦Promijeni profil¦Promeni profil¦Cambiar de perfil¦Changer de profil¦Cambia profilo¦Ander profiel kiezen¦تبديل الملف الشخصي¦Zmień profil¦切换个人资料¦Trocar de perfil¦החלפת פרופיל¦Змінити профіль
OK halten: wählen, ohne abzuspielen¦Hold OK: choose without playing¦OK'i basılı tut: oynatmadan seç¦Drži OK: izaberi bez reprodukcije¦Drži OK: odaberi bez reprodukcije¦Drži OK: izaberi bez reprodukcije¦Mantén OK: elegir sin reproducir¦Maintenir OK : choisir sans lire¦Tieni premuto OK: scegli senza riprodurre¦OK ingedrukt houden: kiezen zonder afspelen¦اضغط مطولاً على OK: الاختيار دون تشغيل¦Przytrzymaj OK: wybierz bez odtwarzania¦长按 OK：仅选择，不播放¦Segure OK: escolher sem reproduzir¦החזק OK: בחירה בלי להפעיל¦Утримуйте OK: вибрати без відтворення
Lange berühren: wählen, ohne abzuspielen¦Touch and hold: choose without playing¦Uzun dokun: oynatmadan seç¦Dodirni i drži: izaberi bez reprodukcije¦Dodirni i drži: odaberi bez reprodukcije¦Dodirni i drži: izaberi bez reprodukcije¦Mantén pulsado: elegir sin reproducir¦Appui long : choisir sans lire¦Tocca e tieni premuto: scegli senza riprodurre¦Lang indrukken: kiezen zonder afspelen¦اضغط مطولاً: الاختيار دون تشغيل¦Dotknij i przytrzymaj: wybierz bez odtwarzania¦长按：仅选择，不播放¦Toque e segure: escolher sem reproduzir¦לחיצה ארוכה: בחירה בלי להפעיל¦Натисніть і утримуйте: вибрати без відтворення
"""
