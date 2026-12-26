# Inventar der App (Stand `dev` d7834887, 21.12.2026)

Grundlage: nur gelesener Code, sofern nicht anders vermerkt. Das Inventar ist nach Bereichen aufgeteilt, damit spätere Arbeitspakete nur den passenden Teil lesen müssen.

| Teil | Bereich |
|---|---|
| [A](inventory/teil-a.md) | App-Rahmen, Startseite, Live, Filme/Serien, Details, Entdecken, Suche, Downloads |
| [B](inventory/teil-b.md) | Player, Player-Panels, Sports Hub, Sport-Daten |
| [C](inventory/teil-c.md) | Einstellungen, Playlists und Import, Profile, Boomer-Modus, Import-Datenstruktur |
| [D](inventory/teil-d.md) | Technik, heutige Gestaltungsgrundlagen, gemeinsame Komponenten, Texte, Bilder, Barrierefreiheit, Tests |

1. **Bildschirme:** Abschnitt „Bildschirme" in A, B, C
2. **Komponenten:** Abschnitt „Komponenten" in A, B, C, dazu „Gemeinsame Komponenten" in D
3. **Die zehn wichtigsten UX-Probleme:** unten
4. **Checkliste für Regressionstests:** Abschnitt „Verhalten je Bildschirm" in A, B, C, zusätzlich `docs/BEHAVIOUR-REGISTER.md`

## Die zehn wichtigsten UX-Probleme

Geordnet nach Wirkung auf Nutzer (TV und Telefon zusammen). Dateien liegen unter `app/src/main/java/com/ipvio/stream/`. **Im Code bestätigt** heißt: Stelle gelesen. **Rechnerisch/vermutet** heißt: abgeleitet, nicht am Gerät gesehen. Auf einem Gerät wurde nichts geprüft. **Gesehen** (gerenderte App im Demo-Modus): Quer, also im normalen Betrieb, ist das Telefon lesbar, zeigt aber die TV-Anordnung mit hoher Kopfzeile, abgeschnittenen Knöpfen und nur ein bis zwei Reihen (`evidence/vorher-telefon-quer.jpg`). Hochkant (`evidence/vorher-tv-telefon.jpg`) ist ein erzwungener Zustand, den Nutzer nur nach Abschalten von „Auf dem Handy im Querformat" sehen.

Rechenbasis: Die Standardgröße ist fest 85 % (`Look.kt:88`, `ThemeMath.kt:177`). Ein Telefon mit 360 × 800 dp hat damit etwa 424 App-dp Breite im Hochformat und 941 × 424 App-dp im Querformat.

### 1. Das Telefon zeigt ein verkleinertes TV-Layout

- **Was passiert:** Die App startet auf dem Telefon immer im Querformat und zeigt dieselben Bildschirme wie am TV. Hochformat gibt es erst nach dem Abschalten einer Einstellung, dann ohne eigenes Layout.
- **Wo:** `MobilePrefs.kt:34-36` (Querformat ist Vorgabe), `SizeClassLogic.kt` (Klasse nach Gerät und kleinster Breite, nicht nach Fenster), `ThemeMath.kt:177-185`, `Profiles.kt:252` (Profilauswahl als Zeile ohne Umbruch).
- **Wen:** Telefon stark, Tablet teilweise.
- **Im Code bestätigt:** Vorgabe Querformat; keine Behandlung der Bildschirmtastatur (`imePadding`, `windowSoftInputMode`, `adjustResize`: 0 Treffer).
- **Rechnerisch/vermutet:** Text und Ziele werden um 15 % kleiner als angegeben; die Tastatur kann Eingabefelder verdecken.
- **Redesign:** Eigenes Telefon-Layout mit eigener Navigation, Hoch- und Querformat ohne Zwang, Layoutwahl nach Gerät **und** Fenstergröße, Abstände für Systemleisten und Tastatur.

### 2. Live TV, Senderliste und TV-Guide passen nur auf breite Bildschirme

- **Was passiert:** Die wichtigste Aufgabe, einen Sender finden, läuft über feste Spalten nebeneinander: Kategorien, Sender, Vorschau.
- **Wo:** `LiveTab.kt:403` (270 dp), `:603` und `:702` (zwei weitere Spalten), `PlayerLive.kt:162` ff. (Senderliste im Player), `PlayerGuide.kt:346` und `:652` (206 + 208 dp), `SearchScreen.kt:389` (feste Suchspalte).
- **Wen:** Telefon stark. Am TV viel Inhalt gleichzeitig, aber bedienbar.
- **Im Code bestätigt:** die festen Breiten.
- **Rechnerisch/vermutet:** Im Hochformat bleiben neben den Kategorien rund 150 dp für zwei Spalten; im Guide belegen Kategorien und Sendernamen zusammen 414 von 424 App-dp.
- **Redesign:** Am Telefon nacheinander statt nebeneinander (Kategorie, Senderliste, Details), Guide als Liste „Jetzt/Danach" je Sender. Am TV Spalten behalten, aber mit klarer Hauptspalte.

### 3. Der Playlist-Import verspricht mehr, als er tut, und zeigt keinen echten Fortschritt

- **Was passiert:** Der Nutzer wählt Sprachen und liest, dass nur diese geladen werden. Standardmäßig lädt die App trotzdem alles und filtert danach. Der Zähler „Einträge geladen" zeigt die Liste im Speicher, nicht den laufenden Import. Kategorien ohne erkannte Sprache erscheinen im ersten Schritt gar nicht. Am Ende fehlt ein Ergebnis.
- **Wo:** `Store.kt:49` (`chooseOnlyDownload` aus), `PlaylistStore.kt:2405-2424`, `LoadingOverlay.kt:57-206`, `ContentChoiceScreen.kt:62` (unbekannte Sprachen ausgefiltert), `PlaylistModeLogic.kt` (Typwahl filtert nur beim Einlesen), `PlaylistStore.kt:3462` (Zahlen nur in der Diagnose).
- **Wen:** beide; am Telefon zusätzlich 3 und 4 feste Spalten (`ContentChoiceScreen.kt:328`).
- **Im Code bestätigt:** alles oben Genannte.
- **Rechnerisch/vermutet:** Wie lange der Import dadurch länger dauert, ist nicht gemessen.
- **Redesign:** Erst fragen, dann laden; Fortschritt je Art; sichtbare Gruppe „Ohne erkennbares Land"; Ergebnis mit Zahlen. Vorschlag in `FUNCTIONAL_PROPOSALS.md`, Abschnitt 4.

### 4. Wichtige Aktionen sind unsichtbar

- **Was passiert:** Favorit setzen, Sender verschieben, ausblenden, Erinnerung setzen und Kategorien ordnen gehen nur über OK lang, die Menü-Taste oder langes Tippen. Auf dem Bildschirm weist fast nichts darauf hin.
- **Wo:** `LiveTab.kt:796` und `:855-856`, `HomeQuickMenu.kt`, `SportUi.kt:244` und `:536` („Erinnern" nur im Menü), `LiveTab.kt:540-580` (bis zu 9 Einträge im Kategorie-Menü).
- **Wen:** beide.
- **Im Code bestätigt:** Die Aktionen hängen an Menü-Taste, OK lang und langem Tippen. Hinweise stehen vor allem in Leerzuständen (`LiveTab.kt:651-652`).
- **Rechnerisch/vermutet:** Dass viele Nutzer sie nicht finden, ist eine fachliche Einschätzung, keine Messung.
- **Redesign:** Die häufigste Nebenaktion sichtbar machen, am TV ein einheitlicher Hinweis auf das Menü, am Telefon ein sichtbarer Knopf je Zeile. Lange Drücken bleibt als Abkürzung.

### 5. Der Player überlädt Einstellungen und hilft bei Fehlern nicht

- **Was passiert:** Das Einstellungsmenü ist eine flache Liste mit Alltäglichem (Bildformat) neben Seltenem (Ton-Verzögerung, Technik-Info). Bei einem Abspielfehler erscheint nur Text ohne Knopf. Am Telefon nennt er die Zurück-Taste und Fernbedienungsrichtungen.
- **Wo:** `PlayerScreen.kt:1983` ff. (Menü), `:1418-1432` (Fehlerbox ohne Aktion), `:802` („Zurück mit der Zurück-Taste."), `:1734` („Links: Senderliste …"), `:1765-1823` (Knopfzeile ohne Umbruch), `PlayerPanels.kt:72` (680 dp breit).
- **Wen:** beide; Telefon zusätzlich durch Breite und Texte.
- **Im Code bestätigt:** Menüaufbau, Texte, fehlende Knöpfe. Die App versucht vorher selbst eine andere Quelle (`:800`).
- **Rechnerisch/vermutet:** Im Hochformat läuft die Knopfzeile über; das 680-dp-Panel mit zwei Spalten wird auf etwa 424 App-dp gestaucht.
- **Redesign:** Einstellungen in wenige Gruppen, Seltenes unter „Mehr"; Fehlerbox mit „Erneut versuchen", „Andere Quelle" (falls vorhanden) und „Zurück"; am Telefon eigene Steuerung.

### 6. Aus 3 Metern schwer lesbar, und Auswahl sieht überall anders aus

- **Was passiert:** Viele Hinweise stehen in 12 bis 14 sp und werden durch die 85-%-Vorgabe noch kleiner. Was gerade ausgewählt ist, wird je nach Bildschirm anders gezeigt. Knöpfe, Karten und Dialoge folgen keinem gemeinsamen Muster.
- **Wo:** `Look.kt:88`; 95 von 672 festen Schriftgrößen liegen bei 14 sp oder darunter (Zählung per Suche); mindestens 7 Fokusdarstellungen und etwa 15 Knopfarten (Inventar D).
- **Wen:** TV stark; am Telefon trifft es Sehschwache und Nutzer von Bildschirmlesern (nur 14 Treffer für `contentDescription`/`semantics` in der ganzen App).
- **Im Code bestätigt:** Vorgabe und Zählungen.
- **Rechnerisch/vermutet:** 14 sp entsprechen am TV rund 12 sp; ob das auf dem Gerät des Nutzers zu klein ist, muss er dort prüfen.
- **Redesign:** Feste Mindestgröße für TV-Text, genau eine Fokusdarstellung, ein Satz Knöpfe und Dialoge, Beschriftungen für Bildschirmleser.

### 7. Zu viele gleich wichtige Aktionen

- **Was passiert:** Auf der Detailseite stehen neben „Abspielen" bis zu acht gleich aussehende Knöpfe über mehrere Zeilen: Meine Liste, Favoriten, Trailer stoppen, Trailer, Extern, Gesehen, Download, Wiedergabeoptionen. Das Match Center hat ein ähnliches Problem.
- **Wo:** `DetailScreen.kt:561-680`, `SportMatch.kt:240` ff.; Bild: `docs/screenshots/movie-detail.jpg`.
- **Wen:** beide.
- **Im Code bestätigt:** Alle nutzen denselben `HeroButton`, nur „Abspielen" ist hervorgehoben. „Meine Liste" und „Favoriten" sind zwei getrennte Merkfunktionen nebeneinander.
- **Rechnerisch/vermutet:** Der Unterschied zwischen beiden ist für neue Nutzer unklar.
- **Redesign:** Eine Hauptaktion, zwei bis drei sichtbare Nebenaktionen, der Rest unter „Mehr". Alle Funktionen bleiben erreichbar.

### 8. Der Sports Hub ist in acht Reiter zerlegt, und dieselbe Taste tut Verschiedenes

- **Was passiert:** Acht Reiter plus eine zweite, ältere Senderseite. Live, Spielplan und Archiv zeigen dieselben Spiele nur nach Zeit getrennt. OK startet in Übersicht und Live den Sender, im Spielplan öffnet es das Match Center.
- **Wo:** `SportHub.kt:132`, `:166` (`allChannels` zeigt die alte Seite), `:425-428` (189 dp hohe Zeile mit 248-dp-Panel), `SportHubLogic.kt:9-20`.
- **Wen:** beide; am Telefon passen Kopfzeile und Panel nicht nebeneinander.
- **Im Code bestätigt:** Reiter, zweite Seite, feste Maße, unterschiedliches OK.
- **Rechnerisch/vermutet:** Im Hochformat blieben rund 150 dp für das wichtigste Spiel.
- **Redesign:** Weniger Bereiche, eine feste Bedeutung für OK, klare Zustände für „kein Spiel", „kein Sender" und „keine Daten". Vorschlag in `FUNCTIONAL_PROPOSALS.md`, Abschnitt 1.

### 9. Der Boomer-Modus ist nicht einfacher und lässt sich schwer verlassen

- **Was passiert:** Verlassen geht nur, indem man 10 Sekunden Zurück hält oder am Touchgerät lang auf die Überschrift tippt, danach mit PIN. Der Modus zeigt das nicht an. Für eine vergessene PIN gibt es keinen Weg. Eine Serie öffnet die volle Detailseite mit allen Knöpfen, ein Film den vollen Player.
- **Wo:** `Boomer.kt:71-75` und `:311`, `MainActivity.kt:1096-1112`, `PlayerScreen.kt:1234-1241` (Hoch, Runter und Programmtasten werden verschluckt).
- **Wen:** beide; besonders die Zielgruppe.
- **Im Code bestätigt:** alles oben Genannte. Zusätzlich ein möglicher Ausschluss nach einer Wiederherstellung, siehe Bugliste Nr. 1.
- **Redesign:** Vorschlag in `FUNCTIONAL_PROPOSALS.md`, Abschnitt 3.

### 10. Einstellungen: 24 Seiten, zusammengehörende Dinge sind verteilt

- **Was passiert:** Die Übersicht hat 24 Kacheln, viele Seiten sind lange Listen. Was von einer Playlist zu sehen ist, steuern vier Stellen: Inhaltsart, Kategorienwahl, Sprachfilter und ausgeblendete Kategorien.
- **Wo:** `SettingsHub.kt:55-81` (24 Seiten), `:1718-1745` (Playlist-Seite verweist auf „Genres & Kategorien"), `PlaylistMode.kt`, `ContentChoiceStore.kt`, `LangFilter.kt`, `IgnoredGroups`.
- **Wen:** beide; am Telefon zusätzlich feste Kachelspalten (`SettingsHub.kt:196-350`).
- **Im Code bestätigt:** Zahl der Seiten, vier getrennte Filter, Verweis. Es gibt eine Suche in den Einstellungen, das mildert das Problem.
- **Redesign:** Weniger, klar benannte Gruppen; alles zu einer Playlist an einem Ort; am Telefon eine einspaltige Liste. Die Seitennummern sind an Suche, Verweise und Zurücksetzen gekoppelt (`SettingsNav`, `SettingsResetLogic`) und müssen erhalten bleiben.

**Knapp nicht unter den zehn:** Die Startseite lässt sich schon anpassen, der Einstieg liegt aber ganz unten, und die angezeigte Reihenfolge weicht von der gespeicherten ab (`FUNCTIONAL_PROPOSALS.md`, Abschnitt 2).

## Bugs und Ideen (nicht Teil des Redesigns)

Nichts davon wird nebenbei behoben. „Bestätigt" heißt im Code gelesen, nicht am Gerät nachgestellt.

| Nr. | Fund | Stelle | Stand |
|---|---|---|---|
| 1 | **Ausschluss möglich:** Eine Sicherung trägt „Boomer-Modus an", aber nie die PIN. Auf einem Gerät ohne PIN startet die App im Boomer-Modus, und keine Eingabe ist gültig. | `Backup.kt:32`, `SyncLogic.kt:27` | bestätigt |
| 2 | Boomer: Hoch, Runter und die Programmtasten tun beim Fernsehen nichts. Angabe „Hoch/Runter zappen" in Inventar C stimmt nicht. | `PlayerScreen.kt:1234-1241` | bestätigt |
| 3 | Boomer: Farbtasten-Belegung, Update-Dialog, „Was ist neu", Sporthinweise und Genre-Anzeige prüfen den Modus nicht. | `MainActivity.kt:172-185, 1131-1143` | bestätigt |
| 4 | Aufnahme löschen ohne Rückfrage. | `LiveSettingsUi.kt:98` | bestätigt |
| 5 | Kategorienwahl hält Sender aus reinen M3U-Listen ohne erkennbare Live-Adresse für Filme; beim eigentlichen Einlesen werden sie richtig Sender. | `Models.kt:487` gegenüber `:597` | bestätigt |
| 6 | Neue Kategorien einer abgewählten Sprache erscheinen nach dem nächsten Aktualisieren wieder. | `ContentChoiceLogic.kt`, `ContentChoiceStore.kt` | bestätigt |
| 7 | Gleicher Kategoriename bei Sendern und Filmen: erscheint nur einmal, Abwählen trifft beide. | `XtreamApi.kt:97` | bestätigt |
| 8 | „Einträge geladen" zählt die Liste im Speicher statt des Imports. | `LoadingOverlay.kt:57-206` | bestätigt |
| 9 | Inhaltsart und Kategorienwahl fehlen in Sicherung und Übertragung. | `PlaylistStore.kt` (`exportLists`) | bestätigt |
| 10 | Hub: „Alle zeigen", „Spielplan" u. a. öffnen auch ausgeblendete Reiter. | `SportHub.kt:171, 439-484` | bestätigt |
| 11 | Spielplan lädt laufende Spiele nicht selbst nach; nur heutige Spiele kommen über den allgemeinen Abruf. | `SportHub.kt:551-576` | bestätigt |
| 12 | Der Fehlerzustand gilt für alle Ligen gemeinsam: Antwortet eine Liga, wirkt die Verbindung gut. | `SportData.kt` (`lastOk`) | bestätigt |
| 13 | Fest englische Texte in deutscher Oberfläche: Live-Leertext, „No category found", „Live sync" samt Zeilen. | `LiveTab.kt:654`, `CategoriesScreen.kt:347`, `DriveUi.kt:120-126` | bestätigt (für „No category found" gibt es einen deutschen Schlüssel) |
| 14 | „Mit Handy bearbeiten" steht zweimal auf der Playlist-Seite. | `SettingsHub.kt:1722, 1730` | bestätigt |
| 15 | Knopf „Ansicht" in der Kopfzeile erscheint nie, weil der einzige Aufruf ihn abschaltet. | `Header.kt:114, 246`, `HomeScreen.kt:683` | bestätigt |
| 16 | Startseite: Zweig „clock" ist unerreichbar. | `HomeScreen.kt:1137` | bestätigt |
| 17 | Kachel-Schalter und „Klassisch" gelten für das ganze Gerät, Reihenfolge und Sichtbarkeit je Profil. | `General.kt:134, 154-155`, `HomeLayout.kt` | bestätigt |
| 18 | Kategorienwahl: „Laden" ohne Auswahl zeigt nur einen roten Text. | `ContentChoiceScreen.kt` | bestätigt |
| 19 | `BrandLockup`, `SectionHeader`, `UpdateCardHost` werden nirgends aufgerufen. | `Brand.kt:28`, `Components.kt:170`, `UpdateCard.kt:31` | bestätigt |
| 20 | Guide-Suche ersetzt `fillMaxWidth` durch feste 720 dp. | `GuideSearch.kt:140` | eher widerlegt: `:10` importiert das Original ausdrücklich, nach den Kotlin-Regeln hat das Vorrang; die eigene Fassung wäre dann nur toter Code (nicht kompiliert geprüft) |
| 21 | Spielerseite: übergebener Startfokus hängt an keinem Element. | `SportLeague.kt:930-932` | offen (Ersatzweg vorhanden, Wirkung am TV prüfen) |
| 22 | „Keine Liga aktiv." verweist auf „Sender" → „Ligen"; diese Wahl gibt es dort nur noch auf der alten Seite. | `SportLeague.kt:521` | bestätigt |
| 23 | Senderliste im Player ohne Leerzustand, Fokus eventuell verloren. | `PlayerLive.kt:162` ff. | offen |
| 24 | Mini-Spielstand, Hinweis und Player-Anzeigen können sich überdecken. | `SportAlerts.kt:244, 282` | offen |
| 25 | „Das Bild hat schon das Format des Fernsehers" erscheint auch am Telefon. | `PlayerScreen.kt:1969` | bestätigt |
| 26 | `focus-check.py` meldet die Reiterzeile der Einstellungen. | `SettingsTabs.kt:70` | offen (Kommentar im Code beschreibt genau diese Falle, nur am TV zu klären) |
| 27 | Feste Dialogbreiten ragen am Telefon über den Rand. | verschiedene | widerlegt für einfache Dialoge (Compose begrenzt sie); echte Brüche sind feste Spalten und Zeilen |
| 28 | PIN-Feld unter der Profilliste eventuell außerhalb des Bildes. | Einstellungen „Profile" | offen |
| 29 | Symbole für Pfeile werden bei Arabisch und Hebräisch eventuell nicht gespiegelt. | Icon-Dateien | offen |
| 30 | Handy-Server nutzt unverschlüsseltes HTTP und einen vierstelligen Code. | `PhoneImport.kt` | bekannt, `CLAUDE.md` §10 |
| 31 | `kotlin-0.0.1.tar.gz` liegt im Repo-Stamm. | Stamm | Datei vorhanden, Zweck offen |

**Ideen, nicht eingeplant:** Inhaltsart und Länderwahl in der Sicherung mitnehmen (siehe Vorschlag 4); die Handy-Webseiten an das neue Aussehen angleichen; den Unterschied zwischen „Meine Liste" und „Favoriten" klären.
