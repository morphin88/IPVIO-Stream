package com.ipvio.stream

// T-479: words of the settings search for what came from dev (smart categories, Anime hub, TV recommendations).
// Format: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it ¦ nl ¦ ar ¦ pl ¦ zh ¦ pt ¦ he ¦ uk.
// Written by the assistant; not yet checked by native speakers.

/** Registers the rows of DictT479. Called once at app start (see Lang.kt). */
fun loadT479Texts() {
    I18nCore.load(DictT479)
}

val DictT479 = """
smart categories slasher sammlung netflix anime¦smart categories slasher collection netflix anime¦akıllı kategoriler slasher koleksiyon netflix anime¦pametne kategorije slasher kolekcija netflix anime¦pametne kategorije slasher zbirka netflix anime¦паметне категорије слешер колекција нетфликс аниме¦categorías inteligentes slasher colección netflix anime¦catégories intelligentes slasher collection netflix anime¦categorie intelligenti slasher raccolta netflix anime¦slimme categorieën slasher verzameling netflix anime¦فئات ذكية مجموعة رعب أنمي netflix¦inteligentne kategorie slasher kolekcja netflix anime¦智能分类 砍杀 合集 netflix 动漫¦categorias inteligentes slasher coleção netflix anime¦קטגוריות חכמות סלאשר אוסף netflix אנימה¦розумні категорії слешер колекція netflix аніме
anime bereich menü¦anime section hub menu¦anime bölümü menü¦anime odjeljak meni¦anime odjeljak izbornik¦аниме одељак мени¦anime sección menú¦anime section menu¦anime sezione menu¦anime onderdeel menu¦أنمي قسم القائمة¦anime sekcja menu¦动漫 专区 菜单¦anime seção menu¦אנימה אזור תפריט¦аніме розділ меню
empfehlung vorschlag startbildschirm android google tv¦recommendation suggestion home screen android google tv¦öneri tavsiye ana ekran android google tv¦preporuka prijedlog početni ekran android google tv¦preporuka prijedlog početni zaslon android google tv¦препорука предлог почетни екран android google tv¦recomendación sugerencia pantalla de inicio android google tv¦recommandation suggestion écran d’accueil android google tv¦consiglio suggerimento schermata home android google tv¦aanbeveling suggestie startscherm android google tv¦اقتراح توصية الشاشة الرئيسية android google tv¦rekomendacja propozycja ekran główny android google tv¦推荐 建议 主屏幕 android google tv¦recomendação sugestão tela inicial android google tv¦המלצה הצעה מסך הבית android google tv¦рекомендація пропозиція головний екран android google tv
"""
