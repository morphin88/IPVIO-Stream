package com.ipvio.stream

// T-682: the setting "Card style" of the channel cards in Live TV.
// Format: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it ¦ nl ¦ ar ¦ pl ¦ zh ¦ pt ¦ he ¦ uk.
// Written by the assistant; not yet checked by native speakers.

/** Registers the rows of DictT682. Called once at app start (see Lang.kt). */
fun loadT682Texts() {
    I18nCore.load(DictT682)
}

val DictT682 = """
Kartenstil¦Card style¦Kart stili¦Stil kartica¦Stil kartica¦Стил картица¦Estilo de tarjetas¦Style des cartes¦Stile delle schede¦Kaartstijl¦نمط البطاقات¦Styl kart¦卡片样式¦Estilo dos cartões¦סגנון כרטיסים¦Стиль карток
Farbig¦Colored¦Renkli¦U boji¦U boji¦У боји¦En color¦Coloré¦A colori¦Gekleurd¦ملوّن¦Kolorowy¦彩色¦Colorido¦צבעוני¦Кольоровий
Farbig: Jede Senderkarte auf der Startseite von Live TV hat hinter dem Logo eine eigene Farbe. Normal: schlichte Karten.¦Colored: every channel card on the start page of Live TV has its own colour behind the logo. Normal: plain cards.¦Renkli: Live TV başlangıç sayfasındaki her kanal kartının logonun arkasında kendi rengi vardır. Normal: sade kartlar.¦U boji: svaka kartica kanala na početnoj stranici Live TV-a ima svoju boju iza logotipa. Normalno: jednostavne kartice.¦U boji: svaka kartica kanala na početnoj stranici Live TV-a ima svoju boju iza logotipa. Normalno: jednostavne kartice.¦У боји: свака картица канала на почетној страници Live TV-а има своју боју иза логотипа. Нормално: једноставне картице.¦En color: cada tarjeta de canal de la página de inicio de Live TV tiene su propio color detrás del logotipo. Normal: tarjetas sencillas.¦Coloré : chaque carte de chaîne de la page d’accueil de Live TV a sa propre couleur derrière le logo. Normal : cartes sobres.¦A colori: ogni scheda canale nella pagina iniziale di Live TV ha un proprio colore dietro il logo. Normale: schede semplici.¦Gekleurd: elke zenderkaart op de startpagina van Live tv heeft een eigen kleur achter het logo. Normaal: eenvoudige kaarten.¦ملوّن: لكل بطاقة قناة في الصفحة الرئيسية للبث المباشر لون خاص خلف الشعار. عادي: بطاقات بسيطة.¦Kolorowy: każda karta kanału na stronie startowej Live TV ma własny kolor za logo. Normalny: proste karty.¦彩色：Live TV 首页的每张频道卡片在台标后面都有自己的颜色。正常：朴素的卡片。¦Colorido: cada cartão de canal na página inicial da Live TV tem sua própria cor atrás do logotipo. Normal: cartões simples.¦צבעוני: לכל כרטיס ערוץ בדף הפתיחה של השידור החי יש צבע משלו מאחורי הלוגו. רגיל: כרטיסים פשוטים.¦Кольоровий: кожна картка каналу на головній сторінці прямого ефіру має власний колір за логотипом. Звичайний: прості картки.
live sender karten farbe¦live channels cards colour color¦canlı kanal kart renk¦uživo kanali kartice boja¦uživo kanali kartice boja¦уживо канали картице боја¦directo canales tarjetas color¦direct chaînes cartes couleur¦diretta canali schede colore¦live zenders kaarten kleur¦مباشر قنوات بطاقات لون¦na żywo kanały karty kolor¦直播 频道 卡片 颜色¦ao vivo canais cartões cor¦שידור חי ערוצים כרטיסים צבע¦прямий ефір канали картки колір
"""
