package com.ipvio.stream

// T-527c: rewind bar of the live player (issue #495). Format: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it ¦ nl ¦ ar ¦ pl ¦ zh ¦ pt ¦ he ¦ uk.
// Written by the assistant; not yet checked by native speakers.

/** Registers the rows of DictT527c. Called once at app start (see Lang.kt). */
fun loadT527cTexts() {
    I18nCore.load(DictT527c)
}

val DictT527c = """
{#0} von {#1} h¦{#0} of {#1} h¦{#0} / {#1} sa¦{#0} od {#1} h¦{#0} od {#1} h¦{#0} od {#1} h¦{#0} de {#1} h¦{#0} sur {#1} h¦{#0} di {#1} h¦{#0} van {#1} u¦{#0} من {#1} س¦{#0} z {#1} godz.¦{#0} / {#1} 小时¦{#0} de {#1} h¦{#0} מתוך {#1} ש׳¦{#0} з {#1} год
Wenig freier Speicher: kürzer als eingestellt¦Low storage: shorter than set¦Boş alan az: ayarlanandan kısa¦Malo slobodnog prostora: kraće od podešenog¦Malo slobodnog prostora: kraće od postavljenog¦Malo slobodnog prostora: kraće od podešenog¦Poco espacio libre: menos de lo configurado¦Peu d'espace libre : plus court que réglé¦Poco spazio libero: meno di quanto impostato¦Weinig vrije opslag: korter dan ingesteld¦مساحة التخزين قليلة: المدة أقصر من المحددة¦Mało wolnego miejsca: krócej niż ustawiono¦存储空间不足：短于设定时间¦Pouco espaço livre: mais curto que o definido¦מעט מקום פנוי: קצר מההגדרה¦Мало вільного місця: коротше, ніж задано
"""
