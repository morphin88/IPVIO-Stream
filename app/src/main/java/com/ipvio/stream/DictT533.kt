package com.ipvio.stream

// T-533: movies start in their original language (PlayLangLogic.original).
// Format: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it ¦ nl ¦ ar ¦ pl ¦ zh ¦ pt ¦ he ¦ uk.
// Written by the assistant; not yet checked by native speakers.

/** Registers the rows of DictT533. Called once at app start (see Lang.kt). */
fun loadT533Texts() {
    I18nCore.load(DictT533)
}

internal const val ORIGINAL_FIRST_HELP = "Filme starten in ihrer Originalsprache, wenn der Anbieter sie hat, auch vor deiner Tonspur. Ein angefangener Film läuft in der zuletzt gesehenen Sprache weiter."

val DictT533 = """
Originalsprache zuerst¦Original language first¦Önce orijinal dil¦Prvo originalni jezik¦Prvo izvorni jezik¦Prvo originalni jezik¦Primero el idioma original¦Langue originale en premier¦Prima la lingua originale¦Originele taal eerst¦اللغة الأصلية أولاً¦Najpierw język oryginalny¦原始语言优先¦Idioma original primeiro¦שפת המקור תחילה¦Спочатку мова оригіналу
Filme starten in ihrer Originalsprache, wenn der Anbieter sie hat, auch vor deiner Tonspur. Ein angefangener Film läuft in der zuletzt gesehenen Sprache weiter.¦Movies start in their original language when the provider has it, even before your audio language. A movie you have started continues in the language watched last.¦Filmler, sağlayıcıda varsa ses dilinden önce orijinal dilinde başlar. Başladığın bir film en son izlediğin dilde devam eder.¦Filmovi počinju na originalnom jeziku ako ga ponuđač ima, čak i prije tvog jezika zvuka. Započeti film se nastavlja na jeziku koji si zadnji gledao.¦Filmovi počinju na izvornom jeziku ako ga pružatelj ima, čak i prije tvog jezika zvuka. Započeti film nastavlja se na jeziku koji si zadnji gledao.¦Filmovi počinju na originalnom jeziku ako ga provajder ima, čak i pre tvog jezika zvuka. Započeti film se nastavlja na jeziku koji si poslednji gledao.¦Las películas empiezan en su idioma original si el proveedor lo tiene, incluso antes que tu idioma de audio. Una película empezada continúa en el último idioma que viste.¦Les films démarrent dans leur langue originale si le fournisseur l’a, même avant ta langue audio. Un film commencé reprend dans la dernière langue regardée.¦I film partono nella lingua originale se il fornitore la offre, anche prima della tua lingua audio. Un film iniziato riprende nell’ultima lingua vista.¦Films starten in hun originele taal als de aanbieder die heeft, ook vóór je audiotaal. Een begonnen film gaat verder in de laatst bekeken taal.¦تبدأ الأفلام بلغتها الأصلية إذا كانت متوفرة لدى المزوّد، حتى قبل لغة الصوت التي اخترتها. ويُستأنف الفيلم الذي بدأته بآخر لغة شاهدته بها.¦Filmy zaczynają się w języku oryginalnym, jeśli dostawca go ma, nawet przed twoim językiem dźwięku. Rozpoczęty film jest wznawiany w ostatnio oglądanym języku.¦如果提供商有原始语言版本，电影会以原始语言开始播放，优先于你的音频语言。已开始观看的电影会以上次观看的语言继续。¦Os filmes começam no idioma original se o fornecedor o tiver, mesmo antes do teu idioma de áudio. Um filme já iniciado continua no último idioma visto.¦סרטים מתחילים בשפת המקור אם היא קיימת אצל הספק, גם לפני שפת השמע שלך. סרט שהתחלת ממשיך בשפה שבה צפית לאחרונה.¦Фільми починаються мовою оригіналу, якщо провайдер її має, навіть перед вашою мовою аудіо. Розпочатий фільм продовжується мовою, якою ви дивилися востаннє.
"""
