package com.ipvio.stream

// T-405: texts of the Discover results and header keys, one row per text in the order of I18nCore.CODES
// (de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it ¦ nl ¦ ar ¦ pl ¦ zh ¦ pt ¦ he ¦ uk). "Discover" is a name in every language.
// Written by the assistant; not yet checked by native speakers. The German text is the translation key (CLAUDE.md section 5).

/** Registers the rows of T-405. Called once at app start (see Lang.kt). */
fun loadT405Texts() = I18nCore.load(DictT405)

val DictT405 = """
Passende Titel¦Matching titles¦Uygun başlıklar¦Odgovarajući naslovi¦Odgovarajući naslovi¦Odgovarajući naslovi¦Títulos que encajan¦Titres assortis¦Titoli adatti¦Passende titels¦عناوين مناسبة¦Pasujące tytuły¦匹配的标题¦Títulos que combinam¦כותרים מתאימים¦Відповідні назви
Discover-Profil¦Discover profile¦Discover profili¦Discover profil¦Discover profil¦Discover profil¦Perfil de Discover¦Profil Discover¦Profilo Discover¦Discover-profiel¦ملف Discover¦Profil Discover¦Discover 资料¦Perfil do Discover¦פרופיל Discover¦Профіль Discover
Discover-Einstellungen¦Discover settings¦Discover ayarları¦Discover postavke¦Discover postavke¦Discover podešavanja¦Ajustes de Discover¦Réglages Discover¦Impostazioni Discover¦Discover-instellingen¦إعدادات Discover¦Ustawienia Discover¦Discover 设置¦Configurações do Discover¦הגדרות Discover¦Налаштування Discover
Für diesen Titel gibt es keinen Trailer¦There is no trailer for this title¦Bu başlık için fragman yok¦Za ovaj naslov nema trailera¦Za ovaj naslov nema trailera¦Za ovaj naslov nema trejlera¦No hay tráiler para este título¦Aucune bande-annonce pour ce titre¦Nessun trailer per questo titolo¦Voor deze titel is geen trailer¦لا يوجد إعلان ترويجي لهذا العنوان¦Ten tytuł nie ma zwiastuna¦此标题没有预告片¦Não há trailer para este título¦אין טריילר לכותר הזה¦Для цієї назви немає трейлера
"""
