package com.ipvio.stream

// T-224e: touch wording of the Live TV hints (empty favorites, empty own list, "add channels" bar). On a phone or tablet there is
// no OK key to hold, so the texts say "touch and hold" and "tap". Format as in DictT222: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it;
// the other languages in their own blocks (German key ¦ text). Written by the assistant; not yet checked by native speakers.

/** Registers the rows of T-224e and the columns for the other languages. Called once at app start (see Lang.kt). */
fun loadT224eTexts() {
    I18nCore.load(DictT224e)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT224eNl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictT224eAr)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictT224ePl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictT224eZh)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictT224ePt)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictT224eHe)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("uk"), DictT224eUk)
}

val DictT224e = """
Einen Sender lange berühren und „Zu Favoriten“ wählen.¦Touch and hold a channel and choose "Add to favorites".¦Bir kanala basılı tutun ve "Favorilere ekle"yi seçin.¦Dugo dodirni kanal i odaberi "Dodaj u favorite".¦Dugo dodirni kanal i odaberi "Dodaj u favorite".¦Dugo dodirni kanal i izaberi "Dodaj u omiljene".¦Mantén pulsado un canal y elige "Añadir a favoritos".¦Appuie longuement sur une chaîne et choisis « Ajouter aux favoris ».¦Tieni premuto su un canale e scegli "Aggiungi ai preferiti".
In „Alle Sender“ oder einer Kategorie einen Sender lange berühren und „Zu …“ wählen.¦In "All channels" or a category, touch and hold a channel and choose "Add to …".¦"Tüm kanallar"da veya bir kategoride bir kanala basılı tutun ve "Ekle …"yi seçin.¦U "Svi kanali" ili kategoriji dugo dodirni kanal i odaberi "Dodaj u …".¦U "Svi kanali" ili kategoriji dugo dodirni kanal i odaberi "Dodaj u …".¦U "Svi kanali" ili kategoriji dugo dodirni kanal i izaberi "Dodaj u …".¦En "Todos los canales" o una categoría, mantén pulsado un canal y elige "Añadir a …".¦Dans « Toutes les chaînes » ou une catégorie, appuie longuement sur une chaîne et choisis « Ajouter à … ».¦In "Tutti i canali" o in una categoria, tieni premuto su un canale e scegli "Aggiungi a …".
“ hinzufügen: Tippe auf einen Sender, um ihn hinzuzufügen oder wieder zu entfernen¦”: tap a channel to add or remove it¦” listesine ekle: bir kanala dokunmak kanalı ekler veya kaldırır¦“: dodir na kanal ga dodaje ili uklanja¦“: dodir na kanal ga dodaje ili uklanja¦“: dodir na kanal ga dodaje ili uklanja¦”: tocar un canal lo añade o lo quita¦» : toucher une chaîne l’ajoute ou la retire¦”: toccare un canale lo aggiunge o lo rimuove
"""

val DictT224eNl = """
Einen Sender lange berühren und „Zu Favoriten“ wählen.¦Houd een zender lang ingedrukt en kies „Naar favorieten”.
In „Alle Sender“ oder einer Kategorie einen Sender lange berühren und „Zu …“ wählen.¦Houd in „Alle zenders” of een categorie een zender lang ingedrukt en kies „Naar …”.
“ hinzufügen: Tippe auf einen Sender, um ihn hinzuzufügen oder wieder zu entfernen¦” toevoegen: tik op een zender om hem toe te voegen of weer te verwijderen
"""

val DictT224eAr = """
Einen Sender lange berühren und „Zu Favoriten“ wählen.¦المس قناة مطولًا واختر «إلى المفضلة».
In „Alle Sender“ oder einer Kategorie einen Sender lange berühren und „Zu …“ wählen.¦في «كل القنوات» أو أي فئة، المس قناة مطولًا واختر «إضافة إلى…».
“ hinzufügen: Tippe auf einen Sender, um ihn hinzuzufügen oder wieder zu entfernen¦» إضافة: المس قناة لإضافتها أو إزالتها
"""

val DictT224ePl = """
Einen Sender lange berühren und „Zu Favoriten“ wählen.¦Przytrzymaj kanał i wybierz „Dodaj do ulubionych”.
In „Alle Sender“ oder einer Kategorie einen Sender lange berühren und „Zu …“ wählen.¦W „Wszystkie kanały” lub w kategorii przytrzymaj kanał i wybierz „Dodaj do …”.
“ hinzufügen: Tippe auf einen Sender, um ihn hinzuzufügen oder wieder zu entfernen¦”: dotknij kanału, aby go dodać lub usunąć
"""

val DictT224eZh = """
Einen Sender lange berühren und „Zu Favoriten“ wählen.¦长按频道并选择「加入收藏」。
In „Alle Sender“ oder einer Kategorie einen Sender lange berühren und „Zu …“ wählen.¦在「全部频道」或某个分类中长按频道并选择「添加到 …」。
“ hinzufügen: Tippe auf einen Sender, um ihn hinzuzufügen oder wieder zu entfernen¦」：点按频道可添加或移除
"""

val DictT224ePt = """
Einen Sender lange berühren und „Zu Favoriten“ wählen.¦Mantenha um canal pressionado e selecione „Adicionar aos favoritos“.
In „Alle Sender“ oder einer Kategorie einen Sender lange berühren und „Zu …“ wählen.¦Em „Todos os canais“ ou em uma categoria, mantenha um canal pressionado e selecione „Adicionar a…“.
“ hinzufügen: Tippe auf einen Sender, um ihn hinzuzufügen oder wieder zu entfernen¦“: toque em um canal para adicionar ou remover
"""

val DictT224eHe = """
Einen Sender lange berühren und „Zu Favoriten“ wählen.¦לחץ לחיצה ארוכה על ערוץ ובחר "הוסף למועדפים".
In „Alle Sender“ oder einer Kategorie einen Sender lange berühren und „Zu …“ wählen.¦ב"כל הערוצים" או בקטגוריה, לחץ לחיצה ארוכה על ערוץ ובחר "הוסף ל…".
“ hinzufügen: Tippe auf einen Sender, um ihn hinzuzufügen oder wieder zu entfernen¦”: הקש על ערוץ כדי להוסיף או להסיר אותו
"""

val DictT224eUk = """
Einen Sender lange berühren und „Zu Favoriten“ wählen.¦Утримай канал натиснутим і вибери «До улюбленого».
In „Alle Sender“ oder einer Kategorie einen Sender lange berühren und „Zu …“ wählen.¦У «Усі канали» або в категорії утримай канал натиснутим і вибери «До …».
“ hinzufügen: Tippe auf einen Sender, um ihn hinzuzufügen oder wieder zu entfernen¦“ додати: торкнись каналу, щоб додати або видалити
"""
