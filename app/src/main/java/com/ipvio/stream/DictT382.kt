package com.ipvio.stream

// T-382: phone remote (quick start bar, touchpad, seek bar, tracks). Format: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it ¦ nl ¦ ar ¦ pl ¦ zh ¦ pt ¦ he ¦ uk.
// Written by the assistant; not yet checked by native speakers.

/** Registers the rows of DictT382. Called once at app start (see Lang.kt). */
fun loadT382Texts() {
    I18nCore.load(DictT382)
}

val DictT382 = """
Schnellstart¦Quick start¦Hızlı başlat¦Brzo pokretanje¦Brzo pokretanje¦Brzo pokretanje¦Inicio rápido¦Accès rapide¦Avvio rapido¦Snel starten¦تشغيل سريع¦Szybki start¦快速启动¦Início rápido¦הפעלה מהירה¦Швидкий запуск
Wischfläche¦Touchpad¦Dokunmatik yüzey¦Površina za prevlačenje¦Površina za povlačenje¦Površina za prevlačenje¦Panel táctil¦Pavé tactile¦Touchpad¦Veegvlak¦لوحة اللمس¦Panel dotykowy¦触控板¦Touchpad¦משטח מגע¦Сенсорна панель
Wischen zum Bewegen, tippen für OK¦Swipe to move, tap for OK¦Gezinmek için kaydırın, OK için dokunun¦Prevucite za kretanje, dodirnite za OK¦Povucite za kretanje, dodirnite za OK¦Prevucite za kretanje, dodirnite za OK¦Desliza para moverte, toca para OK¦Glissez pour naviguer, touchez pour OK¦Scorri per muoverti, tocca per OK¦Veeg om te bewegen, tik voor OK¦اسحب للتنقل وانقر لـ OK¦Przesuń, aby się poruszać, dotknij dla OK¦滑动移动，轻点确认¦Deslize para mover, toque para OK¦החליקו כדי לזוז, הקישו ל-OK¦Проведіть, щоб рухатися, торкніться для OK
Wischfläche anzeigen¦Show touchpad¦Dokunmatik yüzeyi göster¦Prikaži površinu za prevlačenje¦Prikaži površinu za povlačenje¦Prikaži površinu za prevlačenje¦Mostrar panel táctil¦Afficher le pavé tactile¦Mostra touchpad¦Veegvlak tonen¦إظهار لوحة اللمس¦Pokaż panel dotykowy¦显示触控板¦Mostrar touchpad¦הצגת משטח מגע¦Показати сенсорну панель
Steuerkreuz anzeigen¦Show arrow pad¦Yön tuşlarını göster¦Prikaži strelice¦Prikaži strelice¦Prikaži strelice¦Mostrar cruceta¦Afficher les flèches¦Mostra frecce¦Pijltoetsen tonen¦إظهار أزرار الأسهم¦Pokaż strzałki¦显示方向键¦Mostrar setas¦הצגת מקשי החצים¦Показати стрілки
Spur¦Track¦Parça¦Zapis¦Zapis¦Zapis¦Pista¦Piste¦Traccia¦Spoor¦المسار¦Ścieżka¦音轨¦Faixa¦רצועה¦Доріжка
Spulen¦Seek¦Sar¦Premotavanje¦Premotavanje¦Premotavanje¦Buscar posición¦Avancer ou reculer¦Scorri¦Spoelen¦تقديم وترجيع¦Przewijanie¦快进快退¦Avançar ou voltar¦הרצה¦Перемотування
"""
