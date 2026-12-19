package com.ipvio.stream

// T-238: translations of the second and third subtitle language and the "only my subtitle languages" switch (SettingsExtra).
// Format as in DictT210: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it; the other languages in their own blocks (German key ¦ text).
// Written by the assistant; not yet checked by native speakers.

/** Registers the rows of T-238 and the columns for the other languages. Called once at app start (see Lang.kt). */
fun loadT238Texts() {
    I18nCore.load(DictT238)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT238Nl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictT238Ar)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictT238Pl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictT238Zh)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictT238Pt)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictT238He)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("uk"), DictT238Uk)
}

val DictT238 = """
Zweite Untertitelsprache¦Second subtitle language¦İkinci altyazı dili¦Drugi jezik titlova¦Drugi jezik titlova¦Drugi jezik titlova¦Segundo idioma de subtítulos¦Deuxième langue des sous-titres¦Seconda lingua dei sottotitoli
Dritte Untertitelsprache¦Third subtitle language¦Üçüncü altyazı dili¦Treći jezik titlova¦Treći jezik titlova¦Treći jezik titlova¦Tercer idioma de subtítulos¦Troisième langue des sous-titres¦Terza lingua dei sottotitoli
Nur meine Untertitelsprachen suchen¦Search only my subtitle languages¦Yalnızca altyazı dillerimde ara¦Traži samo moje jezike titlova¦Traži samo moje jezike titlova¦Traži samo moje jezike titlova¦Buscar solo en mis idiomas de subtítulos¦Chercher uniquement dans mes langues de sous-titres¦Cerca solo nelle mie lingue dei sottotitoli
Die Untertitel-Suche fragt nur nach den gewählten Sprachen, nicht zusätzlich nach der App-Sprache und Englisch. Die Sprache der App bleibt, wie sie ist.¦The subtitle search asks only for the chosen languages, not also for the app language and English. The app language stays as it is.¦Altyazı araması yalnızca seçilen dilleri sorar, ayrıca uygulama dilini ve İngilizceyi sormaz. Uygulama dili olduğu gibi kalır.¦Pretraga titlova traži samo odabrane jezike, ne i jezik aplikacije i engleski. Jezik aplikacije ostaje kakav jeste.¦Pretraživanje titlova traži samo odabrane jezike, ne i jezik aplikacije i engleski. Jezik aplikacije ostaje nepromijenjen.¦Pretraga titlova traži samo izabrane jezike, ne i jezik aplikacije i engleski. Jezik aplikacije ostaje nepromenjen.¦La búsqueda de subtítulos solo pide los idiomas elegidos, no también el idioma de la app y el inglés. El idioma de la app no cambia.¦La recherche de sous-titres ne demande que les langues choisies, pas en plus la langue de l'app et l'anglais. La langue de l'app reste inchangée.¦La ricerca dei sottotitoli chiede solo le lingue scelte, non anche la lingua dell'app e l'inglese. La lingua dell'app resta invariata.
"""

val DictT238Nl = """
Zweite Untertitelsprache¦Tweede ondertiteltaal
Dritte Untertitelsprache¦Derde ondertiteltaal
Nur meine Untertitelsprachen suchen¦Alleen in mijn ondertiteltalen zoeken
Die Untertitel-Suche fragt nur nach den gewählten Sprachen, nicht zusätzlich nach der App-Sprache und Englisch. Die Sprache der App bleibt, wie sie ist.¦Het zoeken naar ondertitels vraagt alleen naar de gekozen talen, niet ook naar de app-taal en Engels. De app-taal blijft zoals hij is.
"""

val DictT238Ar = """
Zweite Untertitelsprache¦لغة الترجمة الثانية
Dritte Untertitelsprache¦لغة الترجمة الثالثة
Nur meine Untertitelsprachen suchen¦البحث في لغات الترجمة الخاصة بي فقط
Die Untertitel-Suche fragt nur nach den gewählten Sprachen, nicht zusätzlich nach der App-Sprache und Englisch. Die Sprache der App bleibt, wie sie ist.¦يبحث البحث عن الترجمات في اللغات المختارة فقط، وليس أيضًا في لغة التطبيق والإنجليزية. تبقى لغة التطبيق كما هي.
"""

val DictT238Pl = """
Zweite Untertitelsprache¦Drugi język napisów
Dritte Untertitelsprache¦Trzeci język napisów
Nur meine Untertitelsprachen suchen¦Szukaj tylko w moich językach napisów
Die Untertitel-Suche fragt nur nach den gewählten Sprachen, nicht zusätzlich nach der App-Sprache und Englisch. Die Sprache der App bleibt, wie sie ist.¦Wyszukiwanie napisów pyta tylko o wybrane języki, a nie dodatkowo o język aplikacji i angielski. Język aplikacji pozostaje bez zmian.
"""

val DictT238Zh = """
Zweite Untertitelsprache¦第二字幕语言
Dritte Untertitelsprache¦第三字幕语言
Nur meine Untertitelsprachen suchen¦仅搜索我的字幕语言
Die Untertitel-Suche fragt nur nach den gewählten Sprachen, nicht zusätzlich nach der App-Sprache und Englisch. Die Sprache der App bleibt, wie sie ist.¦字幕搜索只查找所选语言，不再额外查找应用语言和英语。应用语言保持不变。
"""

val DictT238Pt = """
Zweite Untertitelsprache¦Segundo idioma das legendas
Dritte Untertitelsprache¦Terceiro idioma das legendas
Nur meine Untertitelsprachen suchen¦Pesquisar só nos meus idiomas de legendas
Die Untertitel-Suche fragt nur nach den gewählten Sprachen, nicht zusätzlich nach der App-Sprache und Englisch. Die Sprache der App bleibt, wie sie ist.¦A pesquisa de legendas pede apenas os idiomas escolhidos, não também o idioma da app e o inglês. O idioma da app mantém-se.
"""

val DictT238He = """
Zweite Untertitelsprache¦שפת כתוביות שנייה
Dritte Untertitelsprache¦שפת כתוביות שלישית
Nur meine Untertitelsprachen suchen¦חיפוש רק בשפות הכתוביות שלי
Die Untertitel-Suche fragt nur nach den gewählten Sprachen, nicht zusätzlich nach der App-Sprache und Englisch. Die Sprache der App bleibt, wie sie ist.¦חיפוש הכתוביות מבקש רק את השפות שנבחרו, ולא גם את שפת האפליקציה ואנגלית. שפת האפליקציה נשארת כפי שהיא.
"""

val DictT238Uk = """
Zweite Untertitelsprache¦Друга мова субтитрів
Dritte Untertitelsprache¦Третя мова субтитрів
Nur meine Untertitelsprachen suchen¦Шукати лише моїми мовами субтитрів
Die Untertitel-Suche fragt nur nach den gewählten Sprachen, nicht zusätzlich nach der App-Sprache und Englisch. Die Sprache der App bleibt, wie sie ist.¦Пошук субтитрів запитує лише вибрані мови, а не ще й мову застосунку та англійську. Мова застосунку не змінюється.
"""
