package com.ipvio.stream

// T-624: notification while a recording is copied to Google Drive (DriveRecUpload.kt).
// Format: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it ¦ nl ¦ ar ¦ pl ¦ zh ¦ pt ¦ he ¦ uk.
// Written by the assistant; not yet checked by native speakers.

/** Registers the rows of DictT624. Called once at app start (see Lang.kt). */
fun loadT624Texts() {
    I18nCore.load(DictT624)
}

val DictT624 = """
Aufnahme wird nach Google Drive kopiert¦Copying recording to Google Drive¦Kayıt Google Drive'a kopyalanıyor¦Snimak se kopira na Google Drive¦Snimka se kopira na Google Drive¦Snimak se kopira na Google Drive¦Copiando la grabación a Google Drive¦Copie de l’enregistrement vers Google Drive¦Copia della registrazione su Google Drive¦Opname wordt naar Google Drive gekopieerd¦جارٍ نسخ التسجيل إلى Google Drive¦Kopiowanie nagrania na Dysk Google¦正在将录制内容复制到 Google Drive¦Copiando a gravação para o Google Drive¦ההקלטה מועתקת אל Google Drive¦Запис копіюється на Google Диск
"""
