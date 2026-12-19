package com.ipvio.stream

// T-262h: texts of the Sports Hub quick settings panel. Format as in DictT262g: main block de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it, the other
// languages in their own blocks (German key ¦ text). Written by the assistant; not yet checked by native speakers. The German text is
// the translation key (CLAUDE.md section 5). The other rows of the panel reuse existing keys (alerts, delay, score overlay, start tab, hide results).

/** Registers the rows of T-262h and the columns for the other languages. Called once at app start (see Lang.kt). */
fun loadT262hTexts() {
    I18nCore.load(DictT262h)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT262hNl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictT262hAr)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictT262hPl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictT262hZh)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictT262hPt)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictT262hHe)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("uk"), DictT262hUk)
}

val DictT262h = """
Schnelleinstellungen¦Quick settings¦Hızlı ayarlar¦Brze postavke¦Brze postavke¦Брзе поставке¦Ajustes rápidos¦Réglages rapides¦Impostazioni rapide
Für den ganzen Sports Hub · Zurück schließt¦For the whole Sports Hub · Back closes¦Tüm Spor Merkezi için · Geri kapatır¦Za cijeli Sports Hub · Nazad zatvara¦Za cijeli Sports Hub · Natrag zatvara¦За цео Sports Hub · Назад затвара¦Para todo el Sports Hub · Atrás cierra¦Pour tout le Sports Hub · Retour ferme¦Per tutto lo Sports Hub · Indietro chiude
Erinnerung für markierte Spiele¦Reminder for games you marked¦İşaretlediğin maçlar için hatırlatma¦Podsjetnik za označene utakmice¦Podsjetnik za označene utakmice¦Подсетник за означене утакмице¦Recordatorio de los partidos marcados¦Rappel pour les matchs marqués¦Promemoria per le partite segnate
Hinweis kurz vor dem Anstoß, auch wenn die Hinweise für deine Teams aus sind¦Alert shortly before kick-off, even when the alerts for your teams are off¦Başlama vuruşundan kısa süre önce uyarı, takımların için uyarılar kapalı olsa bile¦Obavijest neposredno prije početka, čak i kada su obavijesti za tvoje timove isključene¦Obavijest neposredno prije početka, čak i kada su obavijesti za tvoje momčadi isključene¦Обавештење непосредно пре почетка, чак и када су обавештења за твоје тимове искључена¦Aviso poco antes del inicio, aunque los avisos de tus equipos estén desactivados¦Alerte peu avant le coup d'envoi, même si les alertes de tes équipes sont désactivées¦Avviso poco prima del calcio d'inizio, anche se gli avvisi per le tue squadre sono disattivati
Alle Sports-Hub-Einstellungen¦All Sports Hub settings¦Tüm Spor Merkezi ayarları¦Sve postavke Sports Huba¦Sve postavke Sports Huba¦Сва подешавања Sports Huba¦Todos los ajustes del Sports Hub¦Tous les réglages du Sports Hub¦Tutte le impostazioni dello Sports Hub
"""

val DictT262hNl = """
Schnelleinstellungen¦Snelle instellingen
Für den ganzen Sports Hub · Zurück schließt¦Voor de hele Sports Hub · Terug sluit
Erinnerung für markierte Spiele¦Herinnering voor gemarkeerde wedstrijden
Hinweis kurz vor dem Anstoß, auch wenn die Hinweise für deine Teams aus sind¦Melding vlak voor de aftrap, ook als de meldingen voor je teams uit staan
Alle Sports-Hub-Einstellungen¦Alle Sports Hub-instellingen
"""

val DictT262hAr = """
Schnelleinstellungen¦إعدادات سريعة
Für den ganzen Sports Hub · Zurück schließt¦لكل مركز الرياضة · زر الرجوع يغلق
Erinnerung für markierte Spiele¦تذكير بالمباريات التي حدّدتها
Hinweis kurz vor dem Anstoß, auch wenn die Hinweise für deine Teams aus sind¦تنبيه قبل صافرة البداية بقليل، حتى لو كانت تنبيهات فرقك متوقفة
Alle Sports-Hub-Einstellungen¦كل إعدادات مركز الرياضة
"""

val DictT262hPl = """
Schnelleinstellungen¦Szybkie ustawienia
Für den ganzen Sports Hub · Zurück schließt¦Dla całego Sports Hub · Wstecz zamyka
Erinnerung für markierte Spiele¦Przypomnienie o zaznaczonych meczach
Hinweis kurz vor dem Anstoß, auch wenn die Hinweise für deine Teams aus sind¦Powiadomienie tuż przed rozpoczęciem, także gdy powiadomienia dla Twoich drużyn są wyłączone
Alle Sports-Hub-Einstellungen¦Wszystkie ustawienia Sports Hub
"""

val DictT262hZh = """
Schnelleinstellungen¦快捷设置
Für den ganzen Sports Hub · Zurück schließt¦适用于整个体育中心 · 返回键关闭
Erinnerung für markierte Spiele¦已标记比赛的提醒
Hinweis kurz vor dem Anstoß, auch wenn die Hinweise für deine Teams aus sind¦开赛前不久提醒,即使你的球队提醒已关闭
Alle Sports-Hub-Einstellungen¦全部体育中心设置
"""

val DictT262hPt = """
Schnelleinstellungen¦Definições rápidas
Für den ganzen Sports Hub · Zurück schließt¦Para todo o Sports Hub · Voltar fecha
Erinnerung für markierte Spiele¦Lembrete dos jogos marcados
Hinweis kurz vor dem Anstoß, auch wenn die Hinweise für deine Teams aus sind¦Aviso pouco antes do apito inicial, mesmo com os avisos das tuas equipas desligados
Alle Sports-Hub-Einstellungen¦Todas as definições do Sports Hub
"""

val DictT262hHe = """
Schnelleinstellungen¦הגדרות מהירות
Für den ganzen Sports Hub · Zurück schließt¦לכל מרכז הספורט · חזרה סוגרת
Erinnerung für markierte Spiele¦תזכורת למשחקים שסימנת
Hinweis kurz vor dem Anstoß, auch wenn die Hinweise für deine Teams aus sind¦התראה זמן קצר לפני שריקת הפתיחה, גם כשההתראות לקבוצות שלך כבויות
Alle Sports-Hub-Einstellungen¦כל הגדרות מרכז הספורט
"""

val DictT262hUk = """
Schnelleinstellungen¦Швидкі налаштування
Für den ganzen Sports Hub · Zurück schließt¦Для всього Sports Hub · Назад закриває
Erinnerung für markierte Spiele¦Нагадування про позначені матчі
Hinweis kurz vor dem Anstoß, auch wenn die Hinweise für deine Teams aus sind¦Сповіщення перед початком, навіть якщо сповіщення для твоїх команд вимкнені
Alle Sports-Hub-Einstellungen¦Усі налаштування Sports Hub
"""
