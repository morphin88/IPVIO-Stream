package com.ipvio.stream

// T-258: rows for the end-time texts (picture, control bar, settings) that had no dictionary row, and the new
// "End time: text" row. Format as in DictT247: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it; the other languages in their
// own blocks (German key ¦ text). Written by the assistant; not yet checked by native speakers.
// The German text is the translation key (CLAUDE.md section 5) and is copied unchanged from the code.

/** Registers the rows of T-258 and the columns for the other languages. Called once at app start (see Lang.kt). */
fun loadT258Texts() {
    I18nCore.load(DictT258)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT258Nl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictT258Ar)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictT258Pl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictT258Zh)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictT258Pt)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictT258He)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("uk"), DictT258Uk)
}

val DictT258 = """
Endzeit im Bild¦End time on screen¦Ekranda bitiş saati¦Vrijeme završetka na slici¦Vrijeme završetka na slici¦Vreme završetka na slici¦Hora de fin en pantalla¦Heure de fin à l'écran¦Ora di fine sullo schermo
Endzeit: Ort¦End time: position¦Bitiş saati: konum¦Vrijeme završetka: položaj¦Vrijeme završetka: položaj¦Vreme završetka: položaj¦Hora de fin: posición¦Heure de fin : position¦Ora di fine: posizione
Endzeit: Schrift-Deckkraft¦End time: text opacity¦Bitiş saati: yazı opaklığı¦Vrijeme završetka: neprozirnost teksta¦Vrijeme završetka: neprozirnost teksta¦Vreme završetka: neprozirnost teksta¦Hora de fin: opacidad del texto¦Heure de fin : opacité du texte¦Ora di fine: opacità del testo
Endzeit: Größe¦End time: size¦Bitiş saati: boyut¦Vrijeme završetka: veličina¦Vrijeme završetka: veličina¦Vreme završetka: veličina¦Hora de fin: tamaño¦Heure de fin : taille¦Ora di fine: dimensione
Endzeit: Hintergrund¦End time: background¦Bitiş saati: arka plan¦Vrijeme završetka: pozadina¦Vrijeme završetka: pozadina¦Vreme završetka: pozadina¦Hora de fin: fondo¦Heure de fin : arrière-plan¦Ora di fine: sfondo
Endzeit: Hintergrund-Deckkraft¦End time: background opacity¦Bitiş saati: arka plan opaklığı¦Vrijeme završetka: neprozirnost pozadine¦Vrijeme završetka: neprozirnost pozadine¦Vreme završetka: neprozirnost pozadine¦Hora de fin: opacidad del fondo¦Heure de fin : opacité de l'arrière-plan¦Ora di fine: opacità dello sfondo
Endzeit: Text „Endet um“¦End time: text¦Bitiş saati: yazı¦Vrijeme završetka: tekst¦Vrijeme završetka: tekst¦Vreme završetka: tekst¦Hora de fin: texto¦Heure de fin : texte¦Ora di fine: testo
Aus = nur die Uhrzeit auf dem Bild, z. B. 21:45.¦Off = time only on the picture, e.g. 21:45.¦Kapalı = ekranda yalnızca saat, ör. 21:45.¦Isključeno = na slici samo vrijeme, npr. 21:45.¦Isključeno = na slici samo vrijeme, npr. 21:45.¦Isključeno = na slici samo vreme, npr. 21:45.¦Desactivado = en la imagen solo la hora, p. ej. 21:45.¦Désactivé = à l'image seulement l'heure, p. ex. 21:45.¦Disattivato = sull'immagine solo l'ora, es. 21:45.
"""

val DictT258Nl = """
Endzeit im Bild¦Eindtijd in beeld
Endzeit: Ort¦Eindtijd: plaats
Endzeit: Schrift-Deckkraft¦Eindtijd: tekstdekking
Endzeit: Größe¦Eindtijd: grootte
Endzeit: Hintergrund¦Eindtijd: achtergrond
Endzeit: Hintergrund-Deckkraft¦Eindtijd: achtergronddekking
Endzeit: Text „Endet um“¦Eindtijd: tekst
Aus = nur die Uhrzeit auf dem Bild, z. B. 21:45.¦Uit = alleen de tijd in beeld, bv. 21:45.
"""

val DictT258Ar = """
Endzeit im Bild¦وقت الانتهاء على الشاشة
Endzeit: Ort¦وقت الانتهاء: الموقع
Endzeit: Schrift-Deckkraft¦وقت الانتهاء: تعتيم الخط
Endzeit: Größe¦وقت الانتهاء: الحجم
Endzeit: Hintergrund¦وقت الانتهاء: الخلفية
Endzeit: Hintergrund-Deckkraft¦وقت الانتهاء: تعتيم الخلفية
Endzeit: Text „Endet um“¦وقت الانتهاء: النص
Aus = nur die Uhrzeit auf dem Bild, z. B. 21:45.¦إيقاف = الوقت فقط على الشاشة، مثل 21:45.
"""

val DictT258Pl = """
Endzeit im Bild¦Godzina zakończenia na obrazie
Endzeit: Ort¦Godzina zakończenia: pozycja
Endzeit: Schrift-Deckkraft¦Godzina zakończenia: krycie tekstu
Endzeit: Größe¦Godzina zakończenia: rozmiar
Endzeit: Hintergrund¦Godzina zakończenia: tło
Endzeit: Hintergrund-Deckkraft¦Godzina zakończenia: krycie tła
Endzeit: Text „Endet um“¦Godzina zakończenia: tekst
Aus = nur die Uhrzeit auf dem Bild, z. B. 21:45.¦Wył. = na obrazie tylko godzina, np. 21:45.
"""

val DictT258Zh = """
Endzeit im Bild¦画面上的结束时间
Endzeit: Ort¦结束时间：位置
Endzeit: Schrift-Deckkraft¦结束时间：文字不透明度
Endzeit: Größe¦结束时间：大小
Endzeit: Hintergrund¦结束时间：背景
Endzeit: Hintergrund-Deckkraft¦结束时间：背景不透明度
Endzeit: Text „Endet um“¦结束时间：文字
Aus = nur die Uhrzeit auf dem Bild, z. B. 21:45.¦关 = 画面上只显示时间，例如 21:45。
"""

val DictT258Pt = """
Endzeit im Bild¦Horário de término na tela
Endzeit: Ort¦Horário de término: posição
Endzeit: Schrift-Deckkraft¦Horário de término: opacidade do texto
Endzeit: Größe¦Horário de término: tamanho
Endzeit: Hintergrund¦Horário de término: fundo
Endzeit: Hintergrund-Deckkraft¦Horário de término: opacidade do fundo
Endzeit: Text „Endet um“¦Horário de término: texto
Aus = nur die Uhrzeit auf dem Bild, z. B. 21:45.¦Desligado = só o horário na imagem, ex. 21:45.
"""

val DictT258He = """
Endzeit im Bild¦שעת סיום על המסך
Endzeit: Ort¦שעת סיום: מיקום
Endzeit: Schrift-Deckkraft¦שעת סיום: שקיפות טקסט
Endzeit: Größe¦שעת סיום: גודל
Endzeit: Hintergrund¦שעת סיום: רקע
Endzeit: Hintergrund-Deckkraft¦שעת סיום: שקיפות רקע
Endzeit: Text „Endet um“¦שעת סיום: טקסט
Aus = nur die Uhrzeit auf dem Bild, z. B. 21:45.¦כבוי = רק השעה על המסך, למשל 21:45.
"""

val DictT258Uk = """
Endzeit im Bild¦Час завершення на екрані
Endzeit: Ort¦Час завершення: розташування
Endzeit: Schrift-Deckkraft¦Час завершення: непрозорість тексту
Endzeit: Größe¦Час завершення: розмір
Endzeit: Hintergrund¦Час завершення: фон
Endzeit: Hintergrund-Deckkraft¦Час завершення: непрозорість фону
Endzeit: Text „Endet um“¦Час завершення: текст
Aus = nur die Uhrzeit auf dem Bild, z. B. 21:45.¦Вимк. = на зображенні лише час, напр. 21:45.
"""
