package com.ipvio.stream

// T-648: the waiting page on the phone after a playlist was sent.
// Format: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it ¦ nl ¦ ar ¦ pl ¦ zh ¦ pt ¦ he ¦ uk.
// Written by the assistant; not yet checked by native speakers.

/** Registers the rows of DictT648. Called once at app start (see Lang.kt). */
fun loadT648Texts() {
    I18nCore.load(DictT648)
}

val DictT648 = """
Lass diese Seite offen. Fragt der Fernseher nach den Inhalten, kannst du sie gleich hier wählen.¦Keep this page open. When the TV asks for the content, you can choose it right here.¦Bu sayfayı açık tut. Televizyon içerikleri sorduğunda onları hemen buradan seçebilirsin.¦Ostavi ovu stranicu otvorenom. Kada televizor pita za sadržaj, možeš ga odmah izabrati ovdje.¦Ostavi ovu stranicu otvorenom. Kada televizor pita za sadržaj, možeš ga odmah odabrati ovdje.¦Ostavi ovu stranicu otvorenom. Kada televizor pita za sadržaj, možeš odmah da ga izabereš ovde.¦Deja esta página abierta. Cuando el televisor pregunte por el contenido, podrás elegirlo aquí mismo.¦Laisse cette page ouverte. Quand la TV demandera les contenus, tu pourras les choisir ici.¦Lascia aperta questa pagina. Quando il televisore chiede i contenuti, puoi sceglierli subito qui.¦Laat deze pagina open. Als de tv naar de inhoud vraagt, kun je die meteen hier kiezen.¦اترك هذه الصفحة مفتوحة. عندما يسأل التلفاز عن المحتوى، يمكنك اختياره هنا مباشرة.¦Zostaw tę stronę otwartą. Gdy telewizor zapyta o zawartość, wybierzesz ją od razu tutaj.¦请保持此页面打开。当电视询问要加载哪些内容时，可直接在这里选择。¦Deixe esta página aberta. Quando a TV perguntar sobre o conteúdo, você pode escolher aqui mesmo.¦השאר את הדף הזה פתוח. כשהטלוויזיה תשאל על התוכן, אפשר לבחור אותו כאן מיד.¦Не закривайте цю сторінку. Коли телевізор запитає про вміст, ви зможете вибрати його тут.
"""
