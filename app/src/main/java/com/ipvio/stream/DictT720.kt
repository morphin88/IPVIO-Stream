package com.ipvio.stream

// T-720: incognito mode. T-721: profile pictures.
// Format: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it ¦ nl ¦ ar ¦ pl ¦ zh ¦ pt ¦ he ¦ uk.
// Written by the assistant; not yet checked by native speakers.

/** Registers the rows of DictT720. Called once at app start (see Lang.kt). */
fun loadT720Texts() {
    I18nCore.load(DictT720)
}

val DictT720 = """
Inkognito-Modus¦Incognito mode¦Gizli mod¦Inkognito način¦Anonimni način¦Режим без архивирања¦Modo incógnito¦Mode incognito¦Modalità in incognito¦Incognitomodus¦وضع التصفح المتخفي¦Tryb incognito¦无痕模式¦Modo anónimo¦מצב גלישה בסתר¦Режим інкогніто
Inkognito-Modus ein/aus¦Incognito mode on/off¦Gizli mod açık/kapalı¦Inkognito način uklj./isklj.¦Anonimni način uklj./isklj.¦Режим без архивирања укљ./искљ.¦Modo incógnito sí/no¦Mode incognito oui/non¦Modalità in incognito sì/no¦Incognitomodus aan/uit¦تشغيل/إيقاف وضع التصفح المتخفي¦Tryb incognito wł./wył.¦无痕模式开/关¦Modo anónimo ligar/desligar¦הפעלה/כיבוי של מצב סתר¦Режим інкогніто увімк./вимк.
Inkognito¦Incognito¦Gizli¦Inkognito¦Anonimno¦Без архивирања¦Incógnito¦Incognito¦In incognito¦Incognito¦متخفٍ¦Incognito¦无痕¦Anónimo¦סתר¦Інкогніто
Inkognito-Modus an: Es wird nichts gemerkt¦Incognito mode on: nothing is remembered¦Gizli mod açık: hiçbir şey hatırlanmaz¦Inkognito način uključen: ništa se ne pamti¦Anonimni način uključen: ništa se ne pamti¦Режим без архивирања укључен: ништа се не памти¦Modo incógnito activado: no se guarda nada¦Mode incognito activé : rien n’est mémorisé¦Modalità in incognito attiva: non viene memorizzato nulla¦Incognitomodus aan: er wordt niets onthouden¦وضع التصفح المتخفي قيد التشغيل: لا يتم حفظ أي شيء¦Tryb incognito włączony: nic nie jest zapamiętywane¦无痕模式已开启：不会记录任何内容¦Modo anónimo ligado: nada é guardado¦מצב סתר פועל: שום דבר לא נשמר¦Режим інкогніто увімкнено: нічого не запам’ятовується
Inkognito-Modus aus¦Incognito mode off¦Gizli mod kapalı¦Inkognito način isključen¦Anonimni način isključen¦Режим без архивирања искључен¦Modo incógnito desactivado¦Mode incognito désactivé¦Modalità in incognito disattivata¦Incognitomodus uit¦وضع التصفح المتخفي متوقف¦Tryb incognito wyłączony¦无痕模式已关闭¦Modo anónimo desligado¦מצב סתר כבוי¦Режим інкогніто вимкнено
Solange er an ist, merkt sich die App nichts: kein Verlauf, kein „Weiterschauen“, keine Gesehen-Markierung, keine Suchbegriffe. Er endet, wenn du ihn ausschaltest oder die App beendest.¦While it is on, the app remembers nothing: no history, no “Continue watching”, no watched marks, no search terms. It ends when you switch it off or close the app.¦Açıkken uygulama hiçbir şey hatırlamaz: geçmiş, “İzlemeye devam et”, izlendi işareti ve arama terimleri kaydedilmez. Kapattığınızda veya uygulamadan çıktığınızda sona erer.¦Dok je uključen, aplikacija ništa ne pamti: ni historiju, ni „Nastavi gledati“, ni oznake pogledanog, ni pojmove pretrage. Završava kada ga isključite ili zatvorite aplikaciju.¦Dok je uključen, aplikacija ništa ne pamti: ni povijest, ni „Nastavi gledati“, ni oznake pogledanog, ni pojmove pretraživanja. Završava kada ga isključite ili zatvorite aplikaciju.¦Док је укључен, апликација ништа не памти: ни историју, ни „Настави гледање“, ни ознаке одгледаног, ни појмове претраге. Завршава се када га искључите или затворите апликацију.¦Mientras está activado, la app no guarda nada: ni historial, ni «Seguir viendo», ni marcas de visto, ni búsquedas. Termina cuando lo desactivas o cierras la app.¦Tant qu’il est activé, l’app ne mémorise rien : ni historique, ni « Reprendre », ni marques « vu », ni recherches. Il prend fin quand vous le désactivez ou quittez l’app.¦Finché è attiva, l’app non memorizza nulla: niente cronologia, «Continua a guardare», segni di visione o ricerche. Termina quando la disattivi o chiudi l’app.¦Zolang hij aan staat, onthoudt de app niets: geen geschiedenis, geen ‘Verder kijken’, geen bekeken-markering, geen zoektermen. Hij stopt als je hem uitzet of de app afsluit.¦أثناء تشغيله لا يحفظ التطبيق شيئًا: لا سجل ولا «متابعة المشاهدة» ولا علامات المشاهدة ولا عبارات البحث. ينتهي عند إيقافه أو إغلاق التطبيق.¦Gdy jest włączony, aplikacja niczego nie zapamiętuje: ani historii, ani „Oglądaj dalej”, ani oznaczeń obejrzanych, ani wyszukiwań. Kończy się po wyłączeniu lub zamknięciu aplikacji.¦开启期间，应用不会记录任何内容：没有历史记录、“继续观看”、已看标记或搜索词。关闭该模式或退出应用后结束。¦Enquanto estiver ligado, a app não guarda nada: nem histórico, nem “Continuar a ver”, nem marcas de visto, nem pesquisas. Termina quando o desligar ou fechar a app.¦כל עוד הוא פועל האפליקציה לא שומרת דבר: לא היסטוריה, לא „המשך צפייה”, לא סימוני צפייה ולא חיפושים. הוא מסתיים כשמכבים אותו או סוגרים את האפליקציה.¦Поки його увімкнено, застосунок нічого не запам’ятовує: ні історії, ні «Продовжити перегляд», ні позначок переглянутого, ні пошукових запитів. Він завершується, коли ви його вимкнете або закриєте застосунок.
Bild wählen¦Choose picture¦Resim seç¦Odaberi sliku¦Odaberi sliku¦Изабери слику¦Elegir imagen¦Choisir une image¦Scegli immagine¦Afbeelding kiezen¦اختيار صورة¦Wybierz obrazek¦选择头像¦Escolher imagem¦בחירת תמונה¦Вибрати зображення
Kein Bild¦No picture¦Resim yok¦Bez slike¦Bez slike¦Без слике¦Sin imagen¦Aucune image¦Nessuna immagine¦Geen afbeelding¦بدون صورة¦Bez obrazka¦无头像¦Sem imagem¦ללא תמונה¦Без зображення
Katze¦Cat¦Kedi¦Mačka¦Mačka¦Мачка¦Gato¦Chat¦Gatto¦Kat¦قطة¦Kot¦猫¦Gato¦חתול¦Кіт
Hund¦Dog¦Köpek¦Pas¦Pas¦Пас¦Perro¦Chien¦Cane¦Hond¦كلب¦Pies¦狗¦Cão¦כלב¦Собака
Fuchs¦Fox¦Tilki¦Lisica¦Lisica¦Лисица¦Zorro¦Renard¦Volpe¦Vos¦ثعلب¦Lis¦狐狸¦Raposa¦שועל¦Лисиця
Panda¦Panda¦Panda¦Panda¦Panda¦Панда¦Panda¦Panda¦Panda¦Panda¦باندا¦Panda¦熊猫¦Panda¦פנדה¦Панда
Bär¦Bear¦Ayı¦Medvjed¦Medvjed¦Медвед¦Oso¦Ours¦Orso¦Beer¦دب¦Niedźwiedź¦熊¦Urso¦דוב¦Ведмідь
Eule¦Owl¦Baykuş¦Sova¦Sova¦Сова¦Búho¦Hibou¦Gufo¦Uil¦بومة¦Sowa¦猫头鹰¦Coruja¦ינשוף¦Сова
Frosch¦Frog¦Kurbağa¦Žaba¦Žaba¦Жаба¦Rana¦Grenouille¦Rana¦Kikker¦ضفدع¦Żaba¦青蛙¦Sapo¦צפרדע¦Жаба
Pinguin¦Penguin¦Penguen¦Pingvin¦Pingvin¦Пингвин¦Pingüino¦Pingouin¦Pinguino¦Pinguïn¦بطريق¦Pingwin¦企鹅¦Pinguim¦פינגווין¦Пінгвін
Roboter¦Robot¦Robot¦Robot¦Robot¦Робот¦Robot¦Robot¦Robot¦Robot¦روبوت¦Robot¦机器人¦Robô¦רובוט¦Робот
Gespenst¦Ghost¦Hayalet¦Duh¦Duh¦Дух¦Fantasma¦Fantôme¦Fantasma¦Spook¦شبح¦Duch¦幽灵¦Fantasma¦רוח רפאים¦Привид
Außerirdischer¦Alien¦Uzaylı¦Vanzemaljac¦Izvanzemaljac¦Ванземаљац¦Extraterrestre¦Extraterrestre¦Alieno¦Alien¦كائن فضائي¦Kosmita¦外星人¦Extraterrestre¦חייזר¦Прибулець
Rakete¦Rocket¦Roket¦Raketa¦Raketa¦Ракета¦Cohete¦Fusée¦Razzo¦Raket¦صاروخ¦Rakieta¦火箭¦Foguetão¦רקטה¦Ракета
"""
