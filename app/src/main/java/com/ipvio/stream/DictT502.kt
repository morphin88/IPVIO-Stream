package com.ipvio.stream

// T-502: phone as keyboard for input fields on the TV. Format: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it ¦ nl ¦ ar ¦ pl ¦ zh ¦ pt ¦ he ¦ uk.
// Written by the assistant; not yet checked by native speakers.

/** Registers the rows of DictT502. Called once at app start (see Lang.kt). */
fun loadT502Texts() {
    I18nCore.load(DictT502)
}

val DictT502 = """
Mit dem Handy tippen¦Type with your phone¦Telefonla yaz¦Tipkaj telefonom¦Tipkaj mobitelom¦Kucaj telefonom¦Escribir con el móvil¦Écrire avec le téléphone¦Scrivi con il telefono¦Typen met je telefoon¦الكتابة بالهاتف¦Pisz na telefonie¦用手机输入¦Escrever com o celular¦הקלדה מהטלפון¦Друкуйте з телефону
Was du hier tippst, ersetzt den Inhalt am Fernseher.¦What you type here replaces the content on the TV.¦Burada yazdıkların televizyondaki içeriğin yerine geçer.¦Ono što ovdje tipkaš zamjenjuje sadržaj na televizoru.¦Ono što ovdje tipkaš zamjenjuje sadržaj na televizoru.¦Ono što ovde kucaš zamenjuje sadržaj na televizoru.¦Lo que escribas aquí sustituye el contenido en el televisor.¦Ce que vous écrivez ici remplace le contenu sur la télé.¦Quello che scrivi qui sostituisce il contenuto sulla TV.¦Wat je hier typt, vervangt de inhoud op de tv.¦ما تكتبه هنا يحل محل المحتوى على التلفاز.¦To, co tu wpiszesz, zastąpi treść na telewizorze.¦你在此输入的内容会替换电视上的内容。¦O que você digitar aqui substitui o conteúdo na TV.¦מה שתקליד כאן יחליף את התוכן בטלוויזיה.¦Те, що ви тут введете, замінить вміст на телевізорі.
Am Fernseher ist inzwischen ein anderes Feld markiert.¦Another field is selected on the TV now.¦Televizyonda artık başka bir alan seçili.¦Na televizoru je sada označeno drugo polje.¦Na televizoru je sada označeno drugo polje.¦Na televizoru je sada označeno drugo polje.¦Ahora hay otro campo seleccionado en el televisor.¦Un autre champ est maintenant sélectionné sur la télé.¦Ora sulla TV è selezionato un altro campo.¦Op de tv is nu een ander veld geselecteerd.¦تم الآن تحديد حقل آخر على التلفاز.¦Na telewizorze zaznaczone jest teraz inne pole.¦电视上现在选中了另一个输入框。¦Agora outro campo está selecionado na TV.¦כעת נבחר שדה אחר בטלוויזיה.¦На телевізорі тепер вибрано інше поле.
Übernommen.¦Applied.¦Uygulandı.¦Primijenjeno.¦Primijenjeno.¦Primenjeno.¦Aplicado.¦Appliqué.¦Applicato.¦Overgenomen.¦تم التطبيق.¦Zastosowano.¦已应用。¦Aplicado.¦הוחל.¦Застосовано.
Mit dem Handy tippen: „Handy-Suche“¦Type with your phone: “Phone search”¦Telefonla yaz: “Telefonla ara”¦Tipkaj telefonom: „Pretraga telefonom“¦Tipkaj mobitelom: „Pretraga mobitelom“¦Kucaj telefonom: „Pretraga telefonom“¦Escribe con el móvil: «Búsqueda con el móvil»¦Écrire avec le téléphone : « Recherche par téléphone »¦Scrivi con il telefono: «Ricerca dal telefono»¦Typen met je telefoon: ‘Zoeken met je telefoon’¦الكتابة بالهاتف: «البحث من الهاتف»¦Pisz na telefonie: „Wyszukiwanie telefonem”¦用手机输入：“手机搜索”¦Escrever com o celular: “Busca pelo celular”¦הקלדה מהטלפון: „חיפוש בטלפון”¦Друкуйте з телефону: «Пошук з телефону»
Mit dem Handy tippen: Taste „Handy“¦Type with your phone: “Phone” key¦Telefonla yaz: “Telefon” tuşu¦Tipkaj telefonom: tipka „Telefon“¦Tipkaj mobitelom: tipka „Telefon“¦Kucaj telefonom: taster „Telefon“¦Escribe con el móvil: tecla «Teléfono»¦Écrire avec le téléphone : touche « Téléphone »¦Scrivi con il telefono: tasto «Telefono»¦Typen met je telefoon: toets ‘Telefoon’¦الكتابة بالهاتف: زر «الهاتف»¦Pisz na telefonie: klawisz „Telefon”¦用手机输入：“手机”键¦Escrever com o celular: tecla “Celular”¦הקלדה מהטלפון: מקש „טלפון”¦Друкуйте з телефону: клавіша «Телефон»
"""
