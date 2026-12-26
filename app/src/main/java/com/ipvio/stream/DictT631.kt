package com.ipvio.stream

// T-631: button on the series page that hides the episode pictures of this series.
// Format: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it ¦ nl ¦ ar ¦ pl ¦ zh ¦ pt ¦ he ¦ uk.
// Written by the assistant; not yet checked by native speakers.

/** Registers the rows of DictT631. Called once at app start (see Lang.kt). */
fun loadT631Texts() {
    I18nCore.load(DictT631)
}

val DictT631 = """
Folgenbilder ausblenden¦Hide episode pictures¦Bölüm resimlerini gizle¦Sakrij slike epizoda¦Sakrij slike epizoda¦Sakrij slike epizoda¦Ocultar imágenes de episodios¦Masquer les images des épisodes¦Nascondi le immagini degli episodi¦Afbeeldingen van afleveringen verbergen¦إخفاء صور الحلقات¦Ukryj obrazy odcinków¦隐藏剧集图片¦Ocultar imagens dos episódios¦הסתרת תמונות הפרקים¦Приховати зображення серій
Folgenbilder anzeigen¦Show episode pictures¦Bölüm resimlerini göster¦Prikaži slike epizoda¦Prikaži slike epizoda¦Prikaži slike epizoda¦Mostrar imágenes de episodios¦Afficher les images des épisodes¦Mostra le immagini degli episodi¦Afbeeldingen van afleveringen tonen¦عرض صور الحلقات¦Pokaż obrazy odcinków¦显示剧集图片¦Mostrar imagens dos episódios¦הצגת תמונות הפרקים¦Показати зображення серій
"""
