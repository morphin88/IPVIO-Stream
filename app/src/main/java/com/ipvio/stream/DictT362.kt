package com.ipvio.stream

// T-362: the switch "Always show playback options" in Settings > Audio & subtitles (SettingsExtra).
// Format: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it ¦ nl ¦ ar ¦ pl ¦ zh ¦ pt ¦ he ¦ uk.
// Written by the assistant; not yet checked by native speakers.

/** Registers the rows of DictT362. Called once at app start (see Lang.kt). */
fun loadT362Texts() {
    I18nCore.load(DictT362)
}

val DictT362 = """
Wiedergabe-Optionen immer zeigen¦Always show playback options¦Oynatma seçeneklerini her zaman göster¦Uvijek prikaži opcije reprodukcije¦Uvijek prikaži opcije reprodukcije¦Uvek prikaži opcije reprodukcije¦Mostrar siempre las opciones de reproducción¦Toujours afficher les options de lecture¦Mostra sempre le opzioni di riproduzione¦Afspeelopties altijd tonen¦إظهار خيارات التشغيل دائمًا¦Zawsze pokazuj opcje odtwarzania¦始终显示播放选项¦Mostrar sempre as opções de reprodução¦הצג תמיד את אפשרויות ההפעלה¦Завжди показувати параметри відтворення
Titelseiten zeigen Sprache, Qualität und Quelle gleich an, wenn ein Titel mehrere hat. So wählst du vor jedem Abspielen.¦Title pages show the language, quality and source right away when a title has more than one, so you choose before every play.¦Bir başlığın birden fazla dili, kalitesi veya kaynağı varsa başlık sayfası bunları hemen gösterir; böylece her oynatmadan önce seçersin.¦Stranice naslova odmah prikazuju jezik, kvalitet i izvor kada naslov ima više njih, pa biraš prije svake reprodukcije.¦Stranice naslova odmah prikazuju jezik, kvalitetu i izvor kada naslov ima više njih, pa biraš prije svake reprodukcije.¦Stranice naslova odmah prikazuju jezik, kvalitet i izvor kada naslov ima više njih, pa biraš pre svake reprodukcije.¦Las páginas de títulos muestran enseguida el idioma, la calidad y la fuente cuando hay más de uno, así eliges antes de cada reproducción.¦Les pages des titres affichent tout de suite la langue, la qualité et la source quand il y en a plusieurs : tu choisis avant chaque lecture.¦Le pagine dei titoli mostrano subito lingua, qualità e fonte quando ce n'è più di una, così scegli prima di ogni riproduzione.¦Titelpagina's tonen meteen taal, kwaliteit en bron als een titel er meer dan één heeft, zodat je vóór elke weergave kiest.¦تعرض صفحات العناوين اللغة والجودة والمصدر مباشرة عندما يكون للعنوان أكثر من خيار، فتختار قبل كل تشغيل.¦Strony tytułów od razu pokazują język, jakość i źródło, gdy tytuł ma ich kilka, więc wybierasz przed każdym odtworzeniem.¦当一个标题有多个语言、画质或来源时，标题页会立即显示它们，让你在每次播放前选择。¦As páginas dos títulos mostram logo o idioma, a qualidade e a fonte quando há mais de um, para escolheres antes de cada reprodução.¦דפי כותרים מציגים מיד את השפה, האיכות והמקור כשיש לכותר יותר מאחד, כך שאתה בוחר לפני כל הפעלה.¦Сторінки назв одразу показують мову, якість і джерело, якщо їх кілька, тож ви обираєте перед кожним відтворенням.
"""
