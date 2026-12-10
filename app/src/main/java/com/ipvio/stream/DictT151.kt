package com.ipvio.stream

// T-151 (issue #130): texts of the per-game and per-team score alerts. Format as in DictUi: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it.
// Written by the assistant; not yet checked by native speakers (queue D3 / maintainer review).

/** Registers the rows of T-151 and the columns for the other languages. Called once at app start (see Lang.kt). */
fun loadT151Texts() {
    I18nCore.load(DictT151)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT151Nl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictT151Ar)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictT151Pl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictT151Zh)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictT151Pt)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictT151He)
}

val DictT151 = """
Hinweise zu diesem Spiel: An¦Alerts for this game: on¦Bu maç için bildirimler: açık¦Obavijesti za ovu utakmicu: uključeno¦Obavijesti za ovu utakmicu: uključeno¦Obaveštenja za ovu utakmicu: uključeno¦Avisos de este partido: activados¦Alertes pour ce match : activées¦Avvisi per questa partita: attivi
Hinweise zu diesem Spiel: Aus¦Alerts for this game: off¦Bu maç için bildirimler: kapalı¦Obavijesti za ovu utakmicu: isključeno¦Obavijesti za ovu utakmicu: isključeno¦Obaveštenja za ovu utakmicu: isključeno¦Avisos de este partido: desactivados¦Alertes pour ce match : désactivées¦Avvisi per questa partita: disattivati
Stummgeschaltet¦Muted¦Sessize alınanlar¦Isključeno¦Isključeno¦Isključeno¦Silenciados¦Mis en sourdine¦Disattivati
Für diese Teams und Spiele kommen keine Hinweise. Schalte einen Eintrag ein, um die Hinweise wieder zu bekommen.¦No alerts come for these teams and games. Switch an entry on to get its alerts again.¦Bu takım ve maçlar için bildirim gelmez. Bildirimleri yeniden almak için bir girişi açın.¦Za ove timove i utakmice nema obavijesti. Uključi stavku da opet dobiješ obavijesti.¦Za ove timove i utakmice nema obavijesti. Uključi stavku da ponovno dobiješ obavijesti.¦Za ove timove i utakmice nema obaveštenja. Uključi stavku da ponovo dobijaš obaveštenja.¦No llegan avisos de estos equipos y partidos. Activa una entrada para volver a recibir sus avisos.¦Aucune alerte pour ces équipes et ces matchs. Réactivez une entrée pour recevoir de nouveau ses alertes.¦Per queste squadre e partite non arrivano avvisi. Attiva una voce per ricevere di nuovo gli avvisi.
"""

val DictT151Nl = """
Hinweise zu diesem Spiel: An¦Meldingen voor deze wedstrijd: aan
Hinweise zu diesem Spiel: Aus¦Meldingen voor deze wedstrijd: uit
Stummgeschaltet¦Gedempt
Für diese Teams und Spiele kommen keine Hinweise. Schalte einen Eintrag ein, um die Hinweise wieder zu bekommen.¦Voor deze teams en wedstrijden komen geen meldingen. Zet een item aan om de meldingen weer te krijgen.
"""

val DictT151Ar = """
Hinweise zu diesem Spiel: An¦تنبيهات هذه المباراة: مفعّلة
Hinweise zu diesem Spiel: Aus¦تنبيهات هذه المباراة: متوقفة
Stummgeschaltet¦مكتوم
Für diese Teams und Spiele kommen keine Hinweise. Schalte einen Eintrag ein, um die Hinweise wieder zu bekommen.¦لا تصل تنبيهات لهذه الفرق والمباريات. فعّل عنصرًا لاستعادة تنبيهاته.
"""

val DictT151Pl = """
Hinweise zu diesem Spiel: An¦Powiadomienia o tym meczu: włączone
Hinweise zu diesem Spiel: Aus¦Powiadomienia o tym meczu: wyłączone
Stummgeschaltet¦Wyciszone
Für diese Teams und Spiele kommen keine Hinweise. Schalte einen Eintrag ein, um die Hinweise wieder zu bekommen.¦Dla tych drużyn i meczów nie ma powiadomień. Włącz pozycję, aby znów otrzymywać powiadomienia.
"""

val DictT151Zh = """
Hinweise zu diesem Spiel: An¦本场比赛提醒：开
Hinweise zu diesem Spiel: Aus¦本场比赛提醒：关
Stummgeschaltet¦已静音
Für diese Teams und Spiele kommen keine Hinweise. Schalte einen Eintrag ein, um die Hinweise wieder zu bekommen.¦这些球队和比赛不会发送提醒。打开某一项即可恢复其提醒。
"""

val DictT151Pt = """
Hinweise zu diesem Spiel: An¦Alertas deste jogo: ativados
Hinweise zu diesem Spiel: Aus¦Alertas deste jogo: desativados
Stummgeschaltet¦Silenciados
Für diese Teams und Spiele kommen keine Hinweise. Schalte einen Eintrag ein, um die Hinweise wieder zu bekommen.¦Estes times e jogos não enviam alertas. Ative um item para receber os alertas dele de novo.
"""

val DictT151He = """
Hinweise zu diesem Spiel: An¦התראות למשחק הזה: פעיל
Hinweise zu diesem Spiel: Aus¦התראות למשחק הזה: כבוי
Stummgeschaltet¦מושתק
Für diese Teams und Spiele kommen keine Hinweise. Schalte einen Eintrag ein, um die Hinweise wieder zu bekommen.¦לקבוצות ולמשחקים האלה לא מגיעות התראות. הפעל פריט כדי לקבל שוב את ההתראות שלו.
"""
