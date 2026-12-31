package com.ipvio.stream

// T-674: text of the player while a refusal that may be a connection limit is waited out (LiveRecoverLogic.MSG_IN_USE).
// Format: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it ¦ nl ¦ ar ¦ pl ¦ zh ¦ pt ¦ he ¦ uk.
// Written by the assistant; not yet checked by native speakers.

/** Registers the rows of DictT674. Called once at app start (see Lang.kt). */
fun loadT674Texts() {
    I18nCore.load(DictT674)
}

val DictT674 = """
Vielleicht nutzt gerade ein anderes Gerät die Verbindung – neuer Versuch …¦Another device may be using the connection – retrying …¦Bağlantıyı başka bir cihaz kullanıyor olabilir – yeniden deneniyor …¦Možda vezu koristi drugi uređaj – ponovni pokušaj …¦Možda vezu koristi drugi uređaj – ponovni pokušaj …¦Možda vezu koristi drugi uređaj – ponovni pokušaj …¦Puede que otro dispositivo esté usando la conexión – reintentando …¦Un autre appareil utilise peut-être la connexion – nouvelle tentative …¦Forse un altro dispositivo sta usando la connessione – nuovo tentativo …¦Mogelijk gebruikt een ander apparaat de verbinding – opnieuw proberen …¦ربما يستخدم جهاز آخر الاتصال – محاولة جديدة …¦Być może z połączenia korzysta inne urządzenie – ponawianie …¦可能有其他设备正在使用连接 – 正在重试 …¦Outro dispositivo pode estar usando a conexão – tentando novamente …¦ייתכן שמכשיר אחר משתמש בחיבור – מנסים שוב …¦Можливо, з’єднання використовує інший пристрій – повторна спроба …
"""
