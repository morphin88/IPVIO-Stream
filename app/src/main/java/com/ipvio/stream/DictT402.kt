package com.ipvio.stream

// T-402: series page, one row per text in the order of I18nCore.CODES
// (de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it ¦ nl ¦ ar ¦ pl ¦ zh ¦ pt ¦ he ¦ uk). Written by the assistant; not yet checked by native speakers.
// The German text is the translation key (CLAUDE.md section 5).

/** Registers the rows of T-402. Called once at app start (see Lang.kt). */
fun loadT402Texts() = I18nCore.load(DictT402)

val DictT402 = """
Staffel wählen¦Pick season¦Sezon seç¦Odaberi sezonu¦Odaberi sezonu¦Izaberi sezonu¦Elegir temporada¦Choisir une saison¦Scegli stagione¦Seizoen kiezen¦اختر الموسم¦Wybierz sezon¦选择季¦Escolher temporada¦בחירת עונה¦Вибрати сезон
OK halten: gesehen¦Hold OK: watched¦OK basılı tut: izlendi¦Drži OK: pogledano¦Drži OK: pogledano¦Drži OK: pogledano¦Mantén OK: visto¦Maintenir OK : vu¦Tieni OK: visto¦OK ingedrukt: gezien¦اضغط OK مطولاً: تمت المشاهدة¦Przytrzymaj OK: obejrzane¦长按确认键：已看¦Segure OK: assistido¦לחיצה ארוכה על OK: נצפה¦Утримуйте OK: переглянуто
Rechts: nächste Staffel¦Right: next season¦Sağ: sonraki sezon¦Desno: sljedeća sezona¦Desno: sljedeća sezona¦Desno: sledeća sezona¦Derecha: temporada siguiente¦Droite : saison suivante¦Destra: stagione successiva¦Rechts: volgend seizoen¦يمين: الموسم التالي¦W prawo: następny sezon¦右键：下一季¦Direita: próxima temporada¦ימינה: העונה הבאה¦Вправо: наступний сезон
Rechts: nächster Abschnitt¦Right: next section¦Sağ: sonraki bölüm grubu¦Desno: sljedeći dio¦Desno: sljedeći dio¦Desno: sledeći deo¦Derecha: sección siguiente¦Droite : section suivante¦Destra: sezione successiva¦Rechts: volgend deel¦يمين: القسم التالي¦W prawo: następna część¦右键：下一部分¦Direita: próxima seção¦ימינה: החלק הבא¦Вправо: наступний розділ
"""
