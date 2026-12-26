package com.ipvio.stream

// T-369 (#430): texts of the quick settings panel of the Categories screen and the hint in Settings > View.
// de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it, the other languages in their own blocks (German key ¦ text). Written by the assistant;
// not yet checked by native speakers. The German text is the translation key (CLAUDE.md section 5).

/** Registers the rows of T-369 and the columns for the other languages. Called once at app start (see Lang.kt). */
fun loadT369Texts() {
    I18nCore.load(DictT369)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT369Nl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictT369Ar)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictT369Pl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictT369Zh)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictT369Pt)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictT369He)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("uk"), DictT369Uk)
}

val DictT369 = """
Kategorie-Einstellungen¦Category settings¦Kategori ayarları¦Postavke kategorija¦Postavke kategorija¦Подешавања категорија¦Ajustes de categorías¦Réglages des catégories¦Impostazioni categorie
Sortierung der Titel¦Title sort¦Başlık sıralaması¦Sortiranje naslova¦Sortiranje naslova¦Сортирање наслова¦Orden de los títulos¦Tri des titres¦Ordine dei titoli
Wie die Standardsortierung¦Same as default sort¦Varsayılan sıralamayla aynı¦Isto kao zadano sortiranje¦Isto kao zadano razvrstavanje¦Исто као подразумевано сортирање¦Igual que el orden predeterminado¦Comme le tri par défaut¦Come l'ordinamento predefinito
Für Filme und Serien · Zurück schließt¦For movies and series · Back closes¦Filmler ve diziler için · Geri kapatır¦Za filmove i serije · Natrag zatvara¦Za filmove i serije · Natrag zatvara¦За филмове и серије · Назад затвара¦Para películas y series · Atrás cierra¦Pour films et séries · Retour ferme¦Per film e serie · Indietro chiude
Alle Ansichtseinstellungen¦All view settings¦Tüm görünüm ayarları¦Sve postavke prikaza¦Sve postavke prikaza¦Сва подешавања приказа¦Todos los ajustes de vista¦Tous les réglages d'affichage¦Tutte le impostazioni di vista
Die Sortierung der Titel in den Kategorien stellst du in den Schnelleinstellungen der Kategorien ein.¦The title sort inside categories is set in the quick settings of the categories.¦Kategorilerdeki başlık sıralaması, kategorilerin hızlı ayarlarından yapılır.¦Sortiranje naslova unutar kategorija postavlja se u brzim postavkama kategorija.¦Sortiranje naslova unutar kategorija postavlja se u brzim postavkama kategorija.¦Сортирање наслова унутар категорија подешава се у брзим подешавањима категорија.¦El orden de los títulos dentro de las categorías se ajusta en los ajustes rápidos de las categorías.¦Le tri des titres dans les catégories se règle dans les réglages rapides des catégories.¦L'ordinamento dei titoli nelle categorie si imposta nelle impostazioni rapide delle categorie.
"""

val DictT369Nl = """
Kategorie-Einstellungen¦Categorie-instellingen
Sortierung der Titel¦Sortering van titels
Wie die Standardsortierung¦Zoals de standaardsortering
Für Filme und Serien · Zurück schließt¦Voor films en series · Terug sluit
Alle Ansichtseinstellungen¦Alle weergave-instellingen
Die Sortierung der Titel in den Kategorien stellst du in den Schnelleinstellungen der Kategorien ein.¦De sortering van titels in categorieën stel je in via de snelinstellingen van de categorieën.
"""

val DictT369Ar = """
Kategorie-Einstellungen¦إعدادات الفئات
Sortierung der Titel¦ترتيب العناوين
Wie die Standardsortierung¦مثل الترتيب الافتراضي
Für Filme und Serien · Zurück schließt¦للأفلام والمسلسلات · رجوع يغلق
Alle Ansichtseinstellungen¦كل إعدادات العرض
Die Sortierung der Titel in den Kategorien stellst du in den Schnelleinstellungen der Kategorien ein.¦ترتيب العناوين داخل الفئات يُضبط من الإعدادات السريعة للفئات.
"""

val DictT369Pl = """
Kategorie-Einstellungen¦Ustawienia kategorii
Sortierung der Titel¦Sortowanie tytułów
Wie die Standardsortierung¦Jak sortowanie domyślne
Für Filme und Serien · Zurück schließt¦Dla filmów i seriali · Wstecz zamyka
Alle Ansichtseinstellungen¦Wszystkie ustawienia widoku
Die Sortierung der Titel in den Kategorien stellst du in den Schnelleinstellungen der Kategorien ein.¦Sortowanie tytułów w kategoriach ustawiasz w szybkich ustawieniach kategorii.
"""

val DictT369Zh = """
Kategorie-Einstellungen¦分类设置
Sortierung der Titel¦标题排序
Wie die Standardsortierung¦与默认排序相同
Für Filme und Serien · Zurück schließt¦适用于电影和剧集 · 返回关闭
Alle Ansichtseinstellungen¦全部视图设置
Die Sortierung der Titel in den Kategorien stellst du in den Schnelleinstellungen der Kategorien ein.¦分类内的标题排序请在分类的快速设置中设置。
"""

val DictT369Pt = """
Kategorie-Einstellungen¦Definições de categorias
Sortierung der Titel¦Ordenação dos títulos
Wie die Standardsortierung¦Igual à ordenação predefinida
Für Filme und Serien · Zurück schließt¦Para filmes e séries · Voltar fecha
Alle Ansichtseinstellungen¦Todas as definições de vista
Die Sortierung der Titel in den Kategorien stellst du in den Schnelleinstellungen der Kategorien ein.¦A ordenação dos títulos dentro das categorias define-se nas definições rápidas das categorias.
"""

val DictT369He = """
Kategorie-Einstellungen¦הגדרות קטגוריות
Sortierung der Titel¦מיון כותרים
Wie die Standardsortierung¦כמו מיון ברירת המחדל
Für Filme und Serien · Zurück schließt¦לסרטים ולסדרות · חזרה סוגרת
Alle Ansichtseinstellungen¦כל הגדרות התצוגה
Die Sortierung der Titel in den Kategorien stellst du in den Schnelleinstellungen der Kategorien ein.¦את מיון הכותרים בתוך הקטגוריות מגדירים בהגדרות המהירות של הקטגוריות.
"""

val DictT369Uk = """
Kategorie-Einstellungen¦Налаштування категорій
Sortierung der Titel¦Сортування назв
Wie die Standardsortierung¦Як типове сортування
Für Filme und Serien · Zurück schließt¦Для фільмів і серіалів · Назад закриває
Alle Ansichtseinstellungen¦Усі налаштування вигляду
Die Sortierung der Titel in den Kategorien stellst du in den Schnelleinstellungen der Kategorien ein.¦Сортування назв усередині категорій налаштовується у швидких налаштуваннях категорій.
"""
