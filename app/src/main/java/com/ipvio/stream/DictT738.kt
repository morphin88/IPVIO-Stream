package com.ipvio.stream

// T-738: what a Stalker portal gets for an empty serial number and empty device IDs.
// Format: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it ¦ nl ¦ ar ¦ pl ¦ zh ¦ pt ¦ he ¦ uk.
// Written by the assistant; not yet checked by native speakers.

internal const val SEND_EMPTY_HINT = "„Leer senden“ nur wählen, wenn dein Anbieter es verlangt oder die Anmeldung sonst scheitert."

/** Registers the rows of DictT738. Called once at app start (see Lang.kt). */
fun loadT738Texts() {
    I18nCore.load(DictT738)
}

val DictT738 = """
Leere Felder¦Empty fields¦Boş alanlar¦Prazna polja¦Prazna polja¦Празна поља¦Campos vacíos¦Champs vides¦Campi vuoti¦Lege velden¦الحقول الفارغة¦Puste pola¦空白字段¦Campos vazios¦שדות ריקים¦Порожні поля
Leer senden¦Send empty¦Boş gönder¦Pošalji prazno¦Pošalji prazno¦Пошаљи празно¦Enviar vacío¦Envoyer vide¦Invia vuoto¦Leeg verzenden¦إرسال فارغ¦Wysyłaj puste¦发送空值¦Enviar vazio¦שליחה ריקה¦Надсилати порожніми
Leere Felder: Automatisch¦Empty fields: Automatic¦Boş alanlar: Otomatik¦Prazna polja: Automatski¦Prazna polja: Automatski¦Празна поља: Аутоматски¦Campos vacíos: Automático¦Champs vides : Automatique¦Campi vuoti: Automatico¦Lege velden: Automatisch¦الحقول الفارغة: تلقائي¦Puste pola: Automatycznie¦空白字段：自动¦Campos vazios: Automático¦שדות ריקים: אוטומטי¦Порожні поля: Автоматично
Leere Felder: Leer senden¦Empty fields: Send empty¦Boş alanlar: Boş gönder¦Prazna polja: Pošalji prazno¦Prazna polja: Pošalji prazno¦Празна поља: Пошаљи празно¦Campos vacíos: Enviar vacío¦Champs vides : Envoyer vide¦Campi vuoti: Invia vuoto¦Lege velden: Leeg verzenden¦الحقول الفارغة: إرسال فارغ¦Puste pola: Wysyłaj puste¦空白字段：发送空值¦Campos vazios: Enviar vazio¦שדות ריקים: שליחה ריקה¦Порожні поля: Надсилати порожніми
„Leer senden“ nur wählen, wenn dein Anbieter es verlangt oder die Anmeldung sonst scheitert.¦Choose “Send empty” only if your provider requires it or the login fails otherwise.¦“Boş gönder” seçeneğini yalnızca sağlayıcın istiyorsa veya giriş başka türlü başarısız oluyorsa seç.¦„Pošalji prazno“ izaberi samo ako tvoj provajder to traži ili prijava inače ne uspije.¦„Pošalji prazno“ odaberi samo ako tvoj pružatelj to traži ili prijava inače ne uspije.¦„Пошаљи празно“ изабери само ако твој провајдер то тражи или пријава иначе не успе.¦Elige «Enviar vacío» solo si tu proveedor lo exige o si el inicio de sesión falla de otro modo.¦Choisis « Envoyer vide » uniquement si ton fournisseur l'exige ou si la connexion échoue autrement.¦Scegli «Invia vuoto» solo se il tuo fornitore lo richiede o se altrimenti l'accesso non riesce.¦Kies ‘Leeg verzenden’ alleen als je aanbieder het vereist of het inloggen anders mislukt.¦اختر «إرسال فارغ» فقط إذا طلب مزوّد الخدمة ذلك أو إذا فشل تسجيل الدخول بدونه.¦Wybierz „Wysyłaj puste” tylko wtedy, gdy wymaga tego dostawca albo logowanie inaczej się nie udaje.¦仅当服务商要求或否则无法登录时，才选择“发送空值”。¦Escolhe “Enviar vazio” apenas se o teu fornecedor o exigir ou se o início de sessão falhar de outra forma.¦יש לבחור „שליחה ריקה” רק אם הספק דורש זאת או אם ההתחברות נכשלת אחרת.¦Обирай «Надсилати порожніми» лише тоді, коли цього вимагає провайдер або вхід інакше не вдається.
"""
