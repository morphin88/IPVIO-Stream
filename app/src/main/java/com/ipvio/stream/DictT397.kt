package com.ipvio.stream

// T-397: the focus setting of Appearance, one row per text in the order of I18nCore.CODES
// (de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it ¦ nl ¦ ar ¦ pl ¦ zh ¦ pt ¦ he ¦ uk). Written by the assistant; not yet checked by native speakers.
// The German text is the translation key (CLAUDE.md section 5). "Weiß" is translated elsewhere.

/** Registers the rows of T-397. Called once at app start (see Lang.kt). */
fun loadT397Texts() = I18nCore.load(DictT397)

val DictT397 = """
Fokus¦Focus¦Odak¦Fokus¦Fokus¦Fokus¦Foco¦Focus¦Focus¦Focus¦التركيز¦Fokus¦焦点¦Foco¦מיקוד¦Фокус
Akzentfarbe¦Accent colour¦Vurgu rengi¦Boja isticanja¦Boja isticanja¦Boja isticanja¦Color de acento¦Couleur d’accentuation¦Colore in evidenza¦Accentkleur¦لون التمييز¦Kolor akcentu¦强调色¦Cor de destaque¦צבע הדגשה¦Акцентний колір
Nur Umrandung¦Outline only¦Yalnızca çerçeve¦Samo okvir¦Samo obrub¦Samo okvir¦Solo contorno¦Contour uniquement¦Solo contorno¦Alleen omlijning¦إطار فقط¦Tylko obramowanie¦仅边框¦Apenas contorno¦מסגרת בלבד¦Лише рамка
So sieht das ausgewählte Element aus: weiß mit dunkler Schrift, in der Akzentfarbe mit heller Schrift oder nur mit weißem Rahmen.¦How the selected element looks: white with dark text, in the accent colour with light text, or only with a white frame.¦Seçili öğenin görünümü: koyu yazılı beyaz, açık yazılı vurgu rengi veya yalnızca beyaz çerçeve.¦Izgled odabranog elementa: bijelo s tamnim tekstom, u boji isticanja sa svijetlim tekstom ili samo s bijelim okvirom.¦Izgled odabranog elementa: bijelo s tamnim tekstom, u boji isticanja sa svijetlim tekstom ili samo s bijelim obrubom.¦Izgled izabranog elementa: belo sa tamnim tekstom, u boji isticanja sa svetlim tekstom ili samo sa belim okvirom.¦Así se ve el elemento seleccionado: blanco con texto oscuro, en el color de acento con texto claro o solo con un contorno blanco.¦Apparence de l’élément sélectionné : blanc avec texte sombre, dans la couleur d’accentuation avec texte clair ou seulement avec un contour blanc.¦Aspetto dell’elemento selezionato: bianco con testo scuro, nel colore in evidenza con testo chiaro o solo con un contorno bianco.¦Zo ziet het gekozen onderdeel eruit: wit met donkere tekst, in de accentkleur met lichte tekst of alleen met een witte rand.¦مظهر العنصر المحدد: أبيض بنص داكن، أو بلون التمييز بنص فاتح، أو بإطار أبيض فقط.¦Wygląd wybranego elementu: biały z ciemnym tekstem, w kolorze akcentu z jasnym tekstem albo tylko z białą ramką.¦所选项目的样式：白底深色文字、强调色浅色文字，或仅白色边框。¦Aparência do item selecionado: branco com texto escuro, na cor de destaque com texto claro ou apenas com contorno branco.¦כך נראה הפריט הנבחר: לבן עם טקסט כהה, בצבע ההדגשה עם טקסט בהיר או רק עם מסגרת לבנה.¦Вигляд вибраного елемента: білий із темним текстом, в акцентному кольорі зі світлим текстом або лише з білою рамкою.
"""
