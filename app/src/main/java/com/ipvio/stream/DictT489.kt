package com.ipvio.stream

// T-489: ways out when the player is stuck for good (PlayerRecoveryLogic).
// Format: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it ¦ nl ¦ ar ¦ pl ¦ zh ¦ pt ¦ he ¦ uk.
// Written by the assistant; not yet checked by native speakers.

/** Registers the rows of DictT489. Called once at app start (see Lang.kt). */
fun loadT489Texts() {
    I18nCore.load(DictT489)
}

internal const val PLAYER_STALLED = "Es kommen keine Daten mehr vom Anbieter."
internal const val PLAYER_OTHER_SOURCE = "Andere Quelle"

val DictT489 = """
Es kommen keine Daten mehr vom Anbieter.¦The provider has stopped sending data.¦Sağlayıcı artık veri göndermiyor.¦Provajder više ne šalje podatke.¦Pružatelj više ne šalje podatke.¦Provajder više ne šalje podatke.¦El proveedor ha dejado de enviar datos.¦Le fournisseur n'envoie plus de données.¦Il provider non invia più dati.¦De aanbieder stuurt geen gegevens meer.¦توقف المزوّد عن إرسال البيانات.¦Dostawca przestał wysyłać dane.¦提供商已停止发送数据。¦O fornecedor deixou de enviar dados.¦הספק הפסיק לשלוח נתונים.¦Провайдер більше не надсилає дані.
Andere Quelle¦Other source¦Başka kaynak¦Drugi izvor¦Drugi izvor¦Drugi izvor¦Otra fuente¦Autre source¦Altra fonte¦Andere bron¦مصدر آخر¦Inne źródło¦其他来源¦Outra fonte¦מקור אחר¦Інше джерело
"""
