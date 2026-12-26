package com.ipvio.stream

// T-363: the note next to the search hit count about the portal look-up (SearchScreen, StalkerFindLogic.note).
// Format: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it ¦ nl ¦ ar ¦ pl ¦ zh ¦ pt ¦ he ¦ uk.
// Written by the assistant; not yet checked by native speakers.

/** Registers the rows of DictT363. Called once at app start (see Lang.kt). */
fun loadT363Texts() {
    I18nCore.load(DictT363)
}

val DictT363 = """
Suche auch auf dem Portal …¦Searching the portal too …¦Portalda da aranıyor …¦Pretražuje se i portal …¦Pretražuje se i portal …¦Pretražuje se i portal …¦Buscando también en el portal …¦Recherche aussi sur le portail …¦Cerco anche sul portale …¦Zoekt ook op het portaal …¦يتم البحث في البوابة أيضًا …¦Szukam też w portalu …¦也在门户中搜索 …¦A procurar também no portal …¦מחפש גם בפורטל …¦Шукаємо також на порталі …
Portal-Suche geht gleich weiter …¦Portal search continues shortly …¦Portal araması birazdan devam ediyor …¦Pretraga portala se uskoro nastavlja …¦Pretraga portala uskoro se nastavlja …¦Pretraga portala se uskoro nastavlja …¦La búsqueda en el portal sigue en breve …¦La recherche sur le portail reprend bientôt …¦La ricerca sul portale riprende a breve …¦Zoeken op het portaal gaat zo verder …¦سيستمر البحث في البوابة بعد قليل …¦Wyszukiwanie w portalu zaraz będzie kontynuowane …¦门户搜索稍后继续 …¦A pesquisa no portal continua dentro de pouco …¦החיפוש בפורטל יימשך בקרוב …¦Пошук на порталі незабаром продовжиться …
Portal-Suche nicht fertig – versuch es gleich noch mal¦Portal search not finished – try again in a minute¦Portal araması bitmedi – birazdan tekrar dene¦Pretraga portala nije završena – pokušaj ponovo za minut¦Pretraga portala nije dovršena – pokušaj ponovno za minutu¦Pretraga portala nije završena – pokušaj ponovo za minut¦Búsqueda en el portal sin terminar – inténtalo de nuevo en un minuto¦Recherche sur le portail inachevée – réessaie dans une minute¦Ricerca sul portale non finita – riprova tra un minuto¦Zoeken op het portaal niet klaar – probeer het zo opnieuw¦لم يكتمل البحث في البوابة – حاول مجددًا بعد دقيقة¦Wyszukiwanie w portalu niedokończone – spróbuj ponownie za minutę¦门户搜索未完成 – 请稍后再试¦Pesquisa no portal por terminar – tenta de novo daqui a um minuto¦החיפוש בפורטל לא הסתיים – נסה שוב בעוד דקה¦Пошук на порталі не завершено – спробуйте ще раз за хвилину
1 weiterer Titel vom Portal¦1 more title from the portal¦Portaldan 1 başlık daha¦Još 1 naslov s portala¦Još 1 naslov s portala¦Još 1 naslov sa portala¦1 título más del portal¦1 titre de plus depuis le portail¦Un altro titolo dal portale¦1 titel meer van het portaal¦عنوان إضافي واحد من البوابة¦1 tytuł więcej z portalu¦门户中另有 1 个标题¦Mais 1 título do portal¦עוד כותר אחד מהפורטל¦Ще 1 назва з порталу
{0} weitere Titel vom Portal¦{0} more titles from the portal¦Portaldan {0} başlık daha¦Još {0} naslova s portala¦Još {0} naslova s portala¦Još {0} naslova sa portala¦{0} títulos más del portal¦{0} titres de plus depuis le portail¦Altri {0} titoli dal portale¦{0} titels meer van het portaal¦{0} عناوين إضافية من البوابة¦{0} tytułów więcej z portalu¦门户中另有 {0} 个标题¦Mais {0} títulos do portal¦עוד {0} כותרים מהפורטל¦Ще {0} назв із порталу
Portal durchsucht¦Portal searched¦Portal arandı¦Portal pretražen¦Portal pretražen¦Portal pretražen¦Portal revisado¦Portail parcouru¦Portale cercato¦Portaal doorzocht¦تم البحث في البوابة¦Portal przeszukany¦已搜索门户¦Portal pesquisado¦הפורטל נסרק¦Портал переглянуто
"""
