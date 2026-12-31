package com.ipvio.stream

// T-736: VPN, warning when the connection drops.
// Format: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it ¦ nl ¦ ar ¦ pl ¦ zh ¦ pt ¦ he ¦ uk.
// Written by the assistant; not yet checked by native speakers.

internal const val VPN_GONE_TITLE = "VPN getrennt"
internal const val VPN_GONE_TEXT = "Der Verkehr läuft nicht mehr über dieses VPN."
internal const val VPN_SILENT_TITLE = "Der VPN-Server antwortet nicht"
internal const val VPN_SILENT_TEXT = "Die App hat im Moment kein Internet."
internal const val VPN_RECONNECT = "Neu verbinden"
internal const val VPN_NO_SERVER_NAME = "Der Name des VPN-Servers wurde nicht gefunden"

/** Registers the rows of DictT736. Called once at app start (see Lang.kt). */
fun loadT736Texts() {
    I18nCore.load(DictT736)
}

val DictT736 = """
VPN getrennt¦VPN disconnected¦VPN bağlantısı kesildi¦VPN je prekinut¦VPN je prekinut¦VPN је прекинут¦VPN desconectada¦VPN déconnecté¦VPN disconnessa¦VPN-verbinding verbroken¦انقطع اتصال VPN¦VPN rozłączony¦VPN 已断开¦VPN desligada¦ה-VPN התנתק¦VPN відключено
Der Verkehr läuft nicht mehr über dieses VPN.¦Traffic no longer goes through this VPN.¦Trafik artık bu VPN üzerinden gitmiyor.¦Promet više ne ide preko ovog VPN-a.¦Promet više ne ide preko ovog VPN-a.¦Саобраћај више не иде преко овог VPN-а.¦El tráfico ya no pasa por esta VPN.¦Le trafic ne passe plus par ce VPN.¦Il traffico non passa più per questa VPN.¦Het verkeer loopt niet meer via deze VPN.¦لم تعد حركة البيانات تمر عبر شبكة VPN هذه.¦Ruch nie przechodzi już przez ten VPN.¦流量不再经过此 VPN。¦O tráfego já não passa por esta VPN.¦התעבורה כבר לא עוברת דרך ה-VPN הזה.¦Трафік більше не йде через цей VPN.
Der VPN-Server antwortet nicht¦The VPN server does not answer¦VPN sunucusu yanıt vermiyor¦VPN server ne odgovara¦VPN poslužitelj ne odgovara¦VPN сервер не одговара¦El servidor VPN no responde¦Le serveur VPN ne répond pas¦Il server VPN non risponde¦De VPN-server antwoordt niet¦خادم VPN لا يستجيب¦Serwer VPN nie odpowiada¦VPN 服务器无响应¦O servidor VPN não responde¦שרת ה-VPN אינו מגיב¦Сервер VPN не відповідає
Die App hat im Moment kein Internet.¦The app has no internet at the moment.¦Uygulamanın şu anda internet bağlantısı yok.¦Aplikacija trenutno nema internet.¦Aplikacija trenutno nema internet.¦Апликација тренутно нема интернет.¦La app no tiene internet en este momento.¦L’appli n’a pas Internet pour le moment.¦L’app al momento non ha internet.¦De app heeft op dit moment geen internet.¦لا يتوفر للتطبيق إنترنت في الوقت الحالي.¦Aplikacja nie ma teraz internetu.¦应用目前无法访问互联网。¦A app está sem internet neste momento.¦לאפליקציה אין כרגע אינטרנט.¦Застосунок зараз не має інтернету.
Neu verbinden¦Reconnect¦Yeniden bağlan¦Poveži ponovo¦Poveži ponovno¦Повежи поново¦Volver a conectar¦Se reconnecter¦Riconnetti¦Opnieuw verbinden¦إعادة الاتصال¦Połącz ponownie¦重新连接¦Ligar novamente¦התחבר מחדש¦Підключитися знову
Der Name des VPN-Servers wurde nicht gefunden¦The VPN server name was not found¦VPN sunucusunun adı bulunamadı¦Ime VPN servera nije pronađeno¦Naziv VPN poslužitelja nije pronađen¦Име VPN сервера није пронађено¦No se encontró el nombre del servidor VPN¦Le nom du serveur VPN est introuvable¦Nome del server VPN non trovato¦De naam van de VPN-server is niet gevonden¦لم يتم العثور على اسم خادم VPN¦Nie znaleziono nazwy serwera VPN¦未找到 VPN 服务器名称¦O nome do servidor VPN não foi encontrado¦שם שרת ה-VPN לא נמצא¦Ім’я сервера VPN не знайдено
"""
