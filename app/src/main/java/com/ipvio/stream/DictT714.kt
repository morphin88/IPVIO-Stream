package com.ipvio.stream

// T-714: technical window by key (popup or staying), place of the Live TV player buttons, further colour designs.
// Format: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it ¦ nl ¦ ar ¦ pl ¦ zh ¦ pt ¦ he ¦ uk.
// Written by the assistant; not yet checked by native speakers.

/** Registers the rows of DictT714. Called once at app start (see Lang.kt). */
fun loadT714Texts() {
    I18nCore.load(DictT714)
}

val DictT714 = """
Technische Infos (Popup)¦Technical info (popup)¦Teknik bilgiler (kısa süreli)¦Tehničke informacije (kratko)¦Tehničke informacije (kratko)¦Техничке информације (кратко)¦Información técnica (emergente)¦Infos techniques (fenêtre brève)¦Info tecniche (popup)¦Technische info (pop-up)¦معلومات تقنية (نافذة مؤقتة)¦Informacje techniczne (na chwilę)¦技术信息（弹出）¦Informações técnicas (popup)¦מידע טכני (חלון קופץ)¦Технічна інформація (спливне вікно)
Technische Infos (bleiben an)¦Technical info (stays on)¦Teknik bilgiler (açık kalır)¦Tehničke informacije (ostaju)¦Tehničke informacije (ostaju)¦Техничке информације (остају)¦Información técnica (fija)¦Infos techniques (restent affichées)¦Info tecniche (sempre visibili)¦Technische info (blijft staan)¦معلومات تقنية (تبقى ظاهرة)¦Informacje techniczne (na stałe)¦技术信息（常驻）¦Informações técnicas (fixas)¦מידע טכני (נשאר מוצג)¦Технічна інформація (постійно)
Position der Tasten¦Button position¦Düğmelerin konumu¦Položaj dugmadi¦Položaj gumba¦Положај дугмади¦Posición de los botones¦Position des boutons¦Posizione dei pulsanti¦Positie van de knoppen¦موضع الأزرار¦Położenie przycisków¦按钮位置¦Posição dos botões¦מיקום הכפתורים¦Розташування кнопок
Mittig¦Center¦Orta¦Sredina¦Sredina¦Средина¦Centro¦Centre¦Centro¦Midden¦الوسط¦Środek¦居中¦Centro¦מרכז¦По центру
Polarlicht¦Northern lights¦Kuzey ışıkları¦Polarna svjetlost¦Polarna svjetlost¦Поларна светлост¦Aurora boreal¦Aurore boréale¦Aurora boreale¦Noorderlicht¦الشفق القطبي¦Zorza polarna¦极光¦Aurora boreal¦זוהר צפוני¦Полярне сяйво
Kirschblüte¦Cherry blossom¦Kiraz çiçeği¦Trešnjin cvijet¦Trešnjin cvijet¦Трешњин цвет¦Flor de cerezo¦Fleur de cerisier¦Fiore di ciliegio¦Kersenbloesem¦زهر الكرز¦Kwiat wiśni¦樱花¦Flor de cerejeira¦פריחת הדובדבן¦Цвіт вишні
Lagerfeuer¦Campfire¦Kamp ateşi¦Logorska vatra¦Logorska vatra¦Логорска ватра¦Fogata¦Feu de camp¦Falò¦Kampvuur¦نار المخيم¦Ognisko¦篝火¦Fogueira¦מדורה¦Багаття
Limonade¦Lemonade¦Limonata¦Limunada¦Limunada¦Лимунада¦Limonada¦Limonade¦Limonata¦Limonade¦ليمونادة¦Lemoniada¦柠檬水¦Limonada¦לימונדה¦Лимонад
Nebel¦Fog¦Sis¦Magla¦Magla¦Магла¦Niebla¦Brouillard¦Nebbia¦Mist¦ضباب¦Mgła¦雾¦Nevoeiro¦ערפל¦Туман
Espresso¦Espresso¦Espresso¦Espresso¦Espresso¦Еспресо¦Espresso¦Espresso¦Espresso¦Espresso¦إسبريسو¦Espresso¦意式浓缩¦Expresso¦אספרסו¦Еспресо
Weinkeller¦Wine cellar¦Şarap mahzeni¦Vinski podrum¦Vinski podrum¦Вински подрум¦Bodega¦Cave à vin¦Cantina¦Wijnkelder¦قبو النبيذ¦Piwnica winna¦酒窖¦Adega¦מרתף יין¦Винний льох
Lagune¦Lagoon¦Lagün¦Laguna¦Laguna¦Лагуна¦Laguna¦Lagon¦Laguna¦Lagune¦البحيرة¦Laguna¦泻湖¦Lagoa¦לגונה¦Лагуна
Polarnacht¦Polar night¦Kutup gecesi¦Polarna noć¦Polarna noć¦Поларна ноћ¦Noche polar¦Nuit polaire¦Notte polare¦Poolnacht¦الليل القطبي¦Noc polarna¦极夜¦Noite polar¦ליל קוטב¦Полярна ніч
Pflaume¦Plum¦Erik¦Šljiva¦Šljiva¦Шљива¦Ciruela¦Prune¦Prugna¦Pruim¦برقوقي¦Śliwka¦梅子¦Ameixa¦שזיף¦Слива
Petrol¦Teal¦Petrol mavisi¦Tamnotirkizna¦Tamnotirkizna¦Тамнотиркизна¦Azul petróleo¦Bleu pétrole¦Blu petrolio¦Petrol¦أزرق بترولي¦Petrol¦蓝绿¦Azul-petróleo¦טורקיז כהה¦Темна бірюза
"""
