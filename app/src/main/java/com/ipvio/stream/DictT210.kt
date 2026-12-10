package com.ipvio.stream

// T-210: translations of the playlist end date and its reminder (ExpiryEditor, PlaylistExpiry). Format as in DictT208: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it;
// the other languages in their own blocks (German key ¦ text). Written by the assistant; not yet checked by native speakers.

/** Registers the rows of T-210 and the columns for the other languages. Called once at app start (see Lang.kt). */
fun loadT210Texts() {
    I18nCore.load(DictT210)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT210Nl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictT210Ar)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictT210Pl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictT210Zh)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictT210Pt)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictT210He)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("uk"), DictT210Uk)
}

val DictT210 = """
Ablaufdatum¦End date¦Bitiş tarihi¦Datum isteka¦Datum isteka¦Datum isteka¦Fecha de caducidad¦Date de fin¦Data di scadenza
Kein Ablaufdatum gesetzt¦No end date set¦Bitiş tarihi ayarlanmadı¦Datum isteka nije postavljen¦Datum isteka nije postavljen¦Datum isteka nije postavljen¦Sin fecha de caducidad¦Aucune date de fin définie¦Nessuna data di scadenza impostata
Abgelaufen am {0}¦Ended on {0}¦{0} tarihinde sona erdi¦Istekla {0}¦Istekla {0}¦Istekla {0}¦Caducó el {0}¦Terminée le {0}¦Scaduta il {0}
Läuft am {0} ab (noch {1} Tage)¦Ends on {0} ({1} days left)¦{0} tarihinde sona erecek ({1} gün kaldı)¦Ističe {0} (još {1} dana)¦Istječe {0} (još {1} dana)¦Ističe {0} (još {1} dana)¦Caduca el {0} (quedan {1} días)¦Se termine le {0} ({1} jours restants)¦Scade il {0} (mancano {1} giorni)
+1 Woche¦+1 week¦+1 hafta¦+1 sedmica¦+1 tjedan¦+1 nedelja¦+1 semana¦+1 semaine¦+1 settimana
+1 Monat¦+1 month¦+1 ay¦+1 mjesec¦+1 mjesec¦+1 mesec¦+1 mes¦+1 mois¦+1 mese
+1 Jahr¦+1 year¦+1 yıl¦+1 godina¦+1 godina¦+1 godina¦+1 año¦+1 an¦+1 anno
Kein Datum¦No date¦Tarih yok¦Bez datuma¦Bez datuma¦Bez datuma¦Sin fecha¦Aucune date¦Nessuna data
Datum vom Anbieter übernehmen ({0})¦Take date from provider ({0})¦Sağlayıcının tarihini al ({0})¦Preuzmi datum od pružatelja ({0})¦Preuzmi datum od pružatelja ({0})¦Preuzmi datum od provajdera ({0})¦Usar la fecha del proveedor ({0})¦Reprendre la date du fournisseur ({0})¦Usa la data del fornitore ({0})
Erinnerung 7 Tage, 1 Tag und am Tag vor dem Ablauf, als Benachrichtigung. Nach „Übernehmen“ gilt das Datum.¦Reminder 7 days, 1 day and the day before it ends, as a notification. The date applies after "Apply".¦7 gün, 1 gün ve bitişten önceki gün bildirim olarak hatırlatma. Tarih "Uygula" ile geçerli olur.¦Podsjetnik 7 dana, 1 dan i dan prije isteka, kao obavijest. Datum vrijedi nakon „Primijeni“.¦Podsjetnik 7 dana, 1 dan i dan prije isteka, kao obavijest. Datum vrijedi nakon „Primijeni“.¦Podsetnik 7 dana, 1 dan i dan pre isteka, kao obaveštenje. Datum važi nakon „Primeni“.¦Recordatorio 7 días, 1 día y el día antes de caducar, como notificación. La fecha se aplica tras «Aplicar».¦Rappel 7 jours, 1 jour et la veille de la fin, sous forme de notification. La date s'applique après « Appliquer ».¦Promemoria 7 giorni, 1 giorno e il giorno prima della scadenza, come notifica. La data vale dopo «Applica».
Playlist-Ablauf¦Playlist end¦Oynatma listesi bitişi¦Isteka liste¦Istek popisa¦Istek liste¦Caducidad de la lista¦Fin de la liste¦Scadenza playlist
Abgelaufen¦Ended¦Sona erdi¦Istekla¦Istekla¦Istekla¦Caducada¦Terminée¦Scaduta
Läuft heute ab¦Ends today¦Bugün sona eriyor¦Ističe danas¦Istječe danas¦Ističe danas¦Caduca hoy¦Se termine aujourd'hui¦Scade oggi
Läuft morgen ab¦Ends tomorrow¦Yarın sona eriyor¦Ističe sutra¦Istječe sutra¦Ističe sutra¦Caduca mañana¦Se termine demain¦Scade domani
Läuft in {0} Tagen ab¦Ends in {0} days¦{0} gün içinde sona erecek¦Ističe za {0} dana¦Istječe za {0} dana¦Ističe za {0} dana¦Caduca en {0} días¦Se termine dans {0} jours¦Scade tra {0} giorni
"""

val DictT210Nl = """
Ablaufdatum¦Einddatum
Kein Ablaufdatum gesetzt¦Geen einddatum ingesteld
Abgelaufen am {0}¦Verlopen op {0}
Läuft am {0} ab (noch {1} Tage)¦Loopt af op {0} (nog {1} dagen)
+1 Woche¦+1 week
+1 Monat¦+1 maand
+1 Jahr¦+1 jaar
Kein Datum¦Geen datum
Datum vom Anbieter übernehmen ({0})¦Datum van aanbieder overnemen ({0})
Erinnerung 7 Tage, 1 Tag und am Tag vor dem Ablauf, als Benachrichtigung. Nach „Übernehmen“ gilt das Datum.¦Herinnering 7 dagen, 1 dag en de dag voor het einde, als melding. De datum geldt na „Toepassen“.
Playlist-Ablauf¦Einde playlist
Abgelaufen¦Verlopen
Läuft heute ab¦Loopt vandaag af
Läuft morgen ab¦Loopt morgen af
Läuft in {0} Tagen ab¦Loopt af over {0} dagen
"""

val DictT210Ar = """
Ablaufdatum¦تاريخ الانتهاء
Kein Ablaufdatum gesetzt¦لم يتم تحديد تاريخ انتهاء
Abgelaufen am {0}¦انتهت في {0}
Läuft am {0} ab (noch {1} Tage)¦تنتهي في {0} (متبقي {1} أيام)
+1 Woche¦+أسبوع واحد
+1 Monat¦+شهر واحد
+1 Jahr¦+سنة واحدة
Kein Datum¦بدون تاريخ
Datum vom Anbieter übernehmen ({0})¦استخدام تاريخ المزوّد ({0})
Erinnerung 7 Tage, 1 Tag und am Tag vor dem Ablauf, als Benachrichtigung. Nach „Übernehmen“ gilt das Datum.¦تذكير قبل 7 أيام ويوم واحد ويوم الانتهاء، كإشعار. يسري التاريخ بعد «تطبيق».
Playlist-Ablauf¦انتهاء القائمة
Abgelaufen¦منتهية
Läuft heute ab¦تنتهي اليوم
Läuft morgen ab¦تنتهي غداً
Läuft in {0} Tagen ab¦تنتهي خلال {0} أيام
"""

val DictT210Pl = """
Ablaufdatum¦Data zakończenia
Kein Ablaufdatum gesetzt¦Brak daty zakończenia
Abgelaufen am {0}¦Wygasła {0}
Läuft am {0} ab (noch {1} Tage)¦Wygasa {0} (zostało {1} dni)
+1 Woche¦+1 tydzień
+1 Monat¦+1 miesiąc
+1 Jahr¦+1 rok
Kein Datum¦Bez daty
Datum vom Anbieter übernehmen ({0})¦Użyj daty od dostawcy ({0})
Erinnerung 7 Tage, 1 Tag und am Tag vor dem Ablauf, als Benachrichtigung. Nach „Übernehmen“ gilt das Datum.¦Przypomnienie 7 dni, 1 dzień i dzień przed końcem, jako powiadomienie. Data obowiązuje po „Zastosuj”.
Playlist-Ablauf¦Wygaśnięcie playlisty
Abgelaufen¦Wygasła
Läuft heute ab¦Wygasa dziś
Läuft morgen ab¦Wygasa jutro
Läuft in {0} Tagen ab¦Wygasa za {0} dni
"""

val DictT210Zh = """
Ablaufdatum¦到期日期
Kein Ablaufdatum gesetzt¦未设置到期日期
Abgelaufen am {0}¦{0} 已到期
Läuft am {0} ab (noch {1} Tage)¦{0} 到期（还剩 {1} 天）
+1 Woche¦+1 周
+1 Monat¦+1 个月
+1 Jahr¦+1 年
Kein Datum¦无日期
Datum vom Anbieter übernehmen ({0})¦使用服务商的日期（{0}）
Erinnerung 7 Tage, 1 Tag und am Tag vor dem Ablauf, als Benachrichtigung. Nach „Übernehmen“ gilt das Datum.¦提前 7 天、1 天以及到期前一天发送通知提醒。日期在点击“应用”后生效。
Playlist-Ablauf¦播放列表到期
Abgelaufen¦已到期
Läuft heute ab¦今天到期
Läuft morgen ab¦明天到期
Läuft in {0} Tagen ab¦{0} 天后到期
"""

val DictT210Pt = """
Ablaufdatum¦Data de validade
Kein Ablaufdatum gesetzt¦Nenhuma data de validade definida
Abgelaufen am {0}¦Expirou em {0}
Läuft am {0} ab (noch {1} Tage)¦Expira em {0} (faltam {1} dias)
+1 Woche¦+1 semana
+1 Monat¦+1 mês
+1 Jahr¦+1 ano
Kein Datum¦Sem data
Datum vom Anbieter übernehmen ({0})¦Usar a data do provedor ({0})
Erinnerung 7 Tage, 1 Tag und am Tag vor dem Ablauf, als Benachrichtigung. Nach „Übernehmen“ gilt das Datum.¦Lembrete 7 dias, 1 dia e no dia anterior ao fim, como notificação. A data vale após „Aplicar“.
Playlist-Ablauf¦Validade da lista
Abgelaufen¦Expirada
Läuft heute ab¦Expira hoje
Läuft morgen ab¦Expira amanhã
Läuft in {0} Tagen ab¦Expira em {0} dias
"""

val DictT210He = """
Ablaufdatum¦תאריך תפוגה
Kein Ablaufdatum gesetzt¦לא הוגדר תאריך תפוגה
Abgelaufen am {0}¦פג תוקף ב-{0}
Läuft am {0} ab (noch {1} Tage)¦פג ב-{0} (נותרו {1} ימים)
+1 Woche¦+שבוע
+1 Monat¦+חודש
+1 Jahr¦+שנה
Kein Datum¦ללא תאריך
Datum vom Anbieter übernehmen ({0})¦השתמש בתאריך של הספק ({0})
Erinnerung 7 Tage, 1 Tag und am Tag vor dem Ablauf, als Benachrichtigung. Nach „Übernehmen“ gilt das Datum.¦תזכורת 7 ימים, יום אחד ויום לפני התפוגה, כהודעה. התאריך חל לאחר „החל“.
Playlist-Ablauf¦תפוגת רשימה
Abgelaufen¦פגה
Läuft heute ab¦פג היום
Läuft morgen ab¦פג מחר
Läuft in {0} Tagen ab¦פג בעוד {0} ימים
"""

val DictT210Uk = """
Ablaufdatum¦Дата закінчення
Kein Ablaufdatum gesetzt¦Дату закінчення не встановлено
Abgelaufen am {0}¦Закінчився {0}
Läuft am {0} ab (noch {1} Tage)¦Закінчується {0} (залишилось {1} дн.)
+1 Woche¦+1 тиждень
+1 Monat¦+1 місяць
+1 Jahr¦+1 рік
Kein Datum¦Без дати
Datum vom Anbieter übernehmen ({0})¦Взяти дату від провайдера ({0})
Erinnerung 7 Tage, 1 Tag und am Tag vor dem Ablauf, als Benachrichtigung. Nach „Übernehmen“ gilt das Datum.¦Нагадування за 7 днів, за 1 день і в день до закінчення, як сповіщення. Дата діє після «Застосувати».
Playlist-Ablauf¦Закінчення плейлиста
Abgelaufen¦Закінчився
Läuft heute ab¦Закінчується сьогодні
Läuft morgen ab¦Закінчується завтра
Läuft in {0} Tagen ab¦Закінчується через {0} дн.
"""
