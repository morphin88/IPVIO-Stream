# Vorschläge für die vier funktionalen Änderungen

**Freigegeben am 21.12.2026: alle Empfehlungen in den Abschnitten 1 bis 4, dazu Abschnitt 5 auf Wunsch des Nutzers.**

Stand: Phase 1. Grundlage ist gelesener Code (`dev` d7834887). Nichts davon ist gebaut oder auf einem Gerät geprüft.

**Gilt für alle vier:**

- Der Auftrag geht von ViewModels aus, die App hat keine. Zustand liegt in Objekten mit Compose-Zustand (`PlaylistStore`, `HomeLayout`, `Boomer`, `SportFeed`), testbare Logik in `*Logic.kt`. Die Vorschläge führen keine ViewModels ein.
- Namen und Schlüssel der SharedPreferences bleiben, wie sie sind. Neue Schlüssel kommen nur dazu.
- Vorhandene deutsche Texte sind Übersetzungsschlüssel und bleiben. Neue Texte brauchen neue Einträge für alle 16 Sprachen; ohne Eintrag erscheinen sie dort deutsch.
- Dateipfade beziehen sich auf `app/src/main/java/com/ipvio/stream/`.
- Neue Beschriftungen sind Arbeitstitel.

---

## 1. Sports Hub

### Kurzfassung

Aus acht Reitern und einer zweiten Senderseite werden vier Bereiche: **Heute**, **Spielplan**, **Meine Teams & Ligen** und **Sender**. OK auf einem Spiel öffnet überall die Spielseite, dort ist „Live ansehen" bereits ausgewählt. Jeder Bereich sagt klar, ob es kein Spiel, keinen passenden Sender oder keine Daten gibt, und bietet den nächsten sinnvollen Schritt.

### Neue Aufteilung

| Neu | Enthält heute | Inhalt von oben nach unten |
|---|---|---|
| **Heute** | Übersicht, Live | wichtigstes Spiel, das du sehen kannst; läuft jetzt; als Nächstes; Ergebnisse von heute; Nachrichten |
| **Spielplan** | Spielplan, Archiv | Tagesleiste von 7 Tagen zurück bis 14 Tage voraus; Spiele nach Uhrzeit; vergangene Spiele mit Ergebnis und Kennzeichen „Im Archiv" |
| **Meine Teams & Ligen** | Favoriten, Ligen, Teams | deine Teams mit nächstem Spiel; deine Ligen mit Tabelle; Suche nach Teams; alle Ligen |
| **Sender** | Sender, „Alle Sportsender" | Sport, der gerade läuft; später heute; alle Sportsender |

- **Ein Filter statt zwei Leisten:** Sportart und „Nur Favoriten" liegen hinter einem Knopf, der die aktive Auswahl anzeigt.
- **Spielseite:** Hauptaktion „Live ansehen". Darunter Sender, Erinnerung und Mini-Spielstand. Teams und Liga werden über Wappen und Liganame geöffnet, Hinweise zu Spiel und Teams stehen unter „Hinweise". Alle neun heutigen Knöpfe bleiben erreichbar.

### Zustände

| Lage | Anzeige | Nächster Schritt |
|---|---|---|
| Heute keine Spiele | „Heute keine Spiele in deinen Ligen", darunter nächste Spiele deiner Teams, letzte Ergebnisse, Sport im TV-Programm | „Spielplan öffnen" |
| Keine Teams und Ligen gewählt | kurze Erklärung | „Teams auswählen" |
| Sender wird noch gesucht | Karte zeigt „Sender wird gesucht" | keiner, füllt sich selbst |
| Kein passender Sender | „Kein passender Sender in deiner Playlist" | „Sender zuordnen" |
| Datendienst antwortet nicht, alte Daten da | alte Spiele mit „Stand 18:42" oben | „Erneut versuchen" |
| Datendienst antwortet nicht, keine Daten | Hinweis oben, darunter Sport aus dem TV-Programm (braucht den Dienst nicht) | „Erneut versuchen" |
| Live-Ergebnisse ausgeschaltet | Sender und TV-Programm bleiben nutzbar, Hinweis statt Vollbild | „Einschalten" |

Grenze der Daten: Für Tennis, Formel 1, UFC, Golf und Cricket liefert der Dienst nur aktuelle Ereignisse (`SportData.urlFor`). Die Tagesleiste muss das sagen, statt „keine Spiele" zu behaupten.

### Verhalten auf TV

- Vier Bereiche oben, Inhalt darunter. Hoch vom ersten Element führt zum aktiven Bereich, Zurück geht erst dorthin, dann zur Seitenleiste (wie `SportHubLogic.back`).
- OK öffnet die Spielseite, ein zweites OK startet den Sender. Menü oder OK lang bietet „Live ansehen" und „Erinnern" direkt an.

### Verhalten auf Telefon und Tablet

- Hochformat: eine Spalte, das wichtigste Spiel in voller Breite, „Deine Spiele" darunter statt daneben.
- Bereiche als feste Leiste, die nicht seitlich aus dem Bild läuft. Tagesleiste wischbar.
- „Erinnern" und „Sender" als sichtbare Knöpfe, nicht nur durch langes Tippen.
- Tablet quer: Liste links, Spielseite rechts.

### Betroffener Code außerhalb der UI

- `SportHubLogic.kt`: neue reine Funktionen, die gespeicherte Reiter (0 bis 7) auf die vier Bereiche abbilden.
- `SportData.kt`: Zustand je Liga (letzter Abruf, Fehler) statt des gemeinsamen `lastOk`, damit „Stand" und Fehler stimmen. Lesend, keine neuen Adressen.
- `SportFeed`: im Spielplan laufende Spiele des gewählten Tages mit nachladen.
- `SportHubPrefs.kt`: nur Lesezugriff auf die Abbildung.
- „Nächste Spiele" nutzt vorhandene Teamdaten (`SportLeague.kt:185`). Ein Abruf aller Ligen über mehrere Tage ist nicht vorgesehen.

### Datenspeicherung und Migration

- **Bleibt:** `ipvio_sportfavs`, `ipvio_sporthub`, `ipvio_sportfix`, `ipvio_sportleagues`, `ipvio_sportalerts`, `ipvio_sportset` mit `start` und `hidden` in ihrer heutigen Bedeutung, `sport_live` in `ipvio_general`.
- **Abbildung `start`:** 0, 1 → Heute; 2, 7 → Spielplan; 3, 4, 5 → Meine Teams & Ligen; 6 → Sender.
- **Abbildung `hidden`:** Ein Bereich ist nur ausgeblendet, wenn alle seine alten Reiter ausgeblendet sind. Beim Schreiben werden alle zugehörigen Nummern gesetzt, eine ältere App-Version versteht das.
- **Neue Schlüssel:** keine. **`Backup.kt` NAMES:** alles schon enthalten, keine Änderung.

### Risiken

- Wer heute einzelne Reiter ausgeblendet hat, sieht deren Inhalt eventuell wieder.
- OK startet in der Übersicht nicht mehr sofort. Das ist für bestehende Nutzer spürbar.
- Der Datendienst ist inoffiziell und kann jederzeit ausfallen.
- Die alte Senderseite (`SportTab.kt`) enthält Logik im Bildschirmcode. Beim Zusammenlegen kann Verhalten verloren gehen; Checkliste aus Inventar B ist Pflicht.

### Entscheidungen

1. **Acht Reiter zu vier Bereichen zusammenlegen?** Empfehlung: ja.
2. **OK auf einem Spiel:** Spielseite mit vorgewähltem „Live ansehen", oder wie heute teils Sofortstart? Empfehlung: Spielseite, überall gleich.
3. **Einzelne Bereiche weiter ausblendbar?** Empfehlung: ja, nun für vier statt acht.

### Tests ohne Gerät

Abbildung alter Reiter in beide Richtungen (alle 256 Kombinationen von `hidden`), Wahl des wichtigsten Spiels, Zustandswahl aus der Tabelle oben, Fehlerzustand je Liga, Zurück-Verhalten. Screenshots der sieben Zustände für TV und Telefon.

---

## 2. Startseite

### Kurzfassung

Anordnen, Ausblenden, Speichern und Zurücksetzen gibt es schon, aber versteckt in den Einstellungen und mit Abweichungen zwischen Editor und echter Seite. Neu ist das Bearbeiten **direkt auf der Startseite**, mit denselben Namen und derselben Reihenfolge wie im Betrieb. Gespeichert wird weiter an derselben Stelle, vorhandene Anordnungen bleiben.

### Was es gibt und was fehlt

| Ziel | Heute | Lücke |
|---|---|---|
| Ein- und ausblenden | vorhanden, 16 Abschnitte (`HomeLayout.kt:98-115`) | Leere Reihen verschwinden ohne Erklärung, der Editor zeigt sie als „Gezeigt" |
| Umordnen mit Fernbedienung | vorhanden (OK greift, Hoch/Runter) | nur in den Einstellungen |
| Umordnen per Touch | nur Knöpfe „Hoch" und „Runter" | kein Ziehen |
| Sinnvoller Standard | vorhanden | unabhängig davon, was der Nutzer nutzt |
| Zurücksetzen | vorhanden | kein Rückgängig |
| Speichern | je Profil in `ipvio_homelayout` | Kachel-Schalter und „Klassisch" gelten fürs ganze Gerät (`General.kt:134, 154-155`) |
| Leicht zu finden | Knopf ganz unten (`HomeScreen.kt`, `editHome`) und Einstellungen | oben fehlt ein Einstieg |
| Editor zeigt die Wahrheit | teilweise | `BillboardLogic.homeOrder` tauscht „Live TV gerade" an die Stelle der Kacheln; Namen weichen ab („Beste Filme" gegenüber „Top bewertet · Filme") |

### Was sich ändert

- **Bearbeiten an Ort und Stelle:** „Startseite anpassen" macht aus jeder Reihe eine flache Zeile mit Name, kleiner Vorschau, Griff und Schalter.
- **Zwei Gruppen:** „Auf der Startseite" oben, „Ausgeblendet" darunter.
- **Ehrliche Hinweise:** „Zurzeit leer, erscheint sobald Inhalte da sind". Grenzen wie „ab 8 Titeln" bleiben.
- **Fertig, Rückgängig, Standard wiederherstellen.** Rückgängig nimmt die letzte Änderung in der offenen Sitzung zurück.
- **Gleiche Namen** im Editor und auf der Seite; verwendet werden die vorhandenen Reihentitel.
- **Großes Bild:** bleibt immer oben, ist aber ausblendbar (wie heute).

### Verhalten auf TV

- Einstieg über Menü/OK lang auf einem Reihentitel, Knopf am Seitenende und Einstellungen.
- OK greift eine Zeile, Hoch/Runter verschiebt, OK legt ab, Zurück legt ebenfalls ab. Rechts erreicht den Schalter. Der Fokus bleibt auf der bewegten Zeile.

### Verhalten auf Telefon und Tablet

- Einstieg über ein sichtbares Symbol oben auf der Startseite.
- Ziehen am Griff (mindestens 48 dp). „Hoch" und „Runter" bleiben als Aktionen für Bildschirmleser.
- Jedes Gerät speichert für sich. Eine eingespielte Sicherung überträgt die Anordnung aber mit, auch vom TV aufs Telefon.

### Betroffener Code außerhalb der UI

- `HomeLayout.kt`: `move` um „an Position X" ergänzen (Ziehen), Zustand für Rückgängig, neue Abschnitte an sinnvoller Stelle statt am Ende einfügen (`normalize`).
- `BillboardLogic.homeOrder`: Der Editor liest die wirklich angezeigte Reihenfolge und speichert sie bei der ersten Änderung. Danach greift der Tausch nicht mehr.
- `HomeScreen.kt`: eine Funktion „hat der Abschnitt Inhalt?", die Seite und Editor gemeinsam nutzen.

### Datenspeicherung und Migration

- **Bleibt:** `ipvio_homelayout` mit `order` und `hidden` samt aller 16 Kennungen, `home_tiles` und `home_classic` in `ipvio_general`.
- **Migration:** keine. Ohne gespeicherte Werte gilt der Standard, gespeicherte Anordnungen bleiben unverändert. Ein neuer Standard erreicht deshalb nur Profile, die nie etwas geändert haben.
- **Neue Schlüssel:** keine. **`Backup.kt` NAMES:** schon enthalten.

### Risiken

- Fokus und Rückkehr auf der Startseite hängen an globalen Objekten (`HomeReturn`, `LastFocus`, `RowStates`). Der Bearbeitungsmodus muss sie sauber verlassen.
- Ein neuer Standard verändert die Startseite für alle, die nie etwas geändert haben.
- Fällt „Klassisch" weg, verlieren Nutzer eine vorhandene Option.

### Entscheidungen

1. **Zwei Startseiten behalten („Große Vorschau" und „Klassisch")?** Empfehlung: nur noch eine, denn sonst muss jeder Bildschirm doppelt gestaltet werden. Das entfernt eine Funktion und braucht ausdrücklich deine Freigabe. Der Schlüssel bleibt gespeichert.
2. **Standardreihenfolge:** Empfehlung: großes Bild, Weiterschauen, Live TV gerade, Meine Liste, Neue Filme, Neue Serien, dann der Rest wie heute.
3. **Filme- und Serien-Bereich ebenfalls anpassbar?** Empfehlung: nein, nur die Startseite.

### Tests ohne Gerät

Einfügen neuer Abschnitte, Verschieben an eine Position, Tausch „Live TV gerade"/Kacheln vor und nach dem ersten Speichern, Rückgängig, Zurücksetzen, alte gespeicherte Werte einlesen. Screenshots des Bearbeitungsmodus für TV und Telefon. Ziehen und Fokus nur am Gerät.

---

## 3. Boomer-Modus

### Kurzfassung

Der Modus zeigt nur noch drei Dinge: **Fernsehen**, **Weiterschauen** und **Filme und Serien**, mit wenigen großen Kacheln und klaren Worten. Alles dahinter wird ebenfalls einfach: eigene Serienseite, eigene Player-Bedienung, keine fremden Dialoge. Hinein geht es in drei Schritten, hinaus über einen sichtbaren Knopf, auch bei vergessener PIN.

### Hinein

1. **Was soll zu sehen sein?** Vorschlag aus den Favoriten, änderbar.
2. **Wie groß?** „Groß" oder „Sehr groß", mit Vorschau.
3. **Schutz und Start:** PIN beim Verlassen ja oder nein, automatischer Start nach dem Einschalten, dann „Einfachen Modus starten".

Vor dem Start steht dort, wie man wieder hinauskommt. Einstieg in den Einstellungen und beim ersten Start der App als leise Option.

### Hinaus

- Sichtbarer Knopf **„Einfachen Modus beenden"** als letztes Element der Seite, nie als Startfokus. Danach eine Rückfrage in klaren Worten, bei gesetztem Schutz die PIN.
- 10 Sekunden Zurück halten und langes Tippen auf die Überschrift bleiben als Abkürzung.
- **PIN vergessen:** Neben der Eingabe steht „PIN vergessen?". Dieser Weg verlangt eine bewusste, langsame Handlung (OK 10 Sekunden halten) und beendet **nur** den Modus. Die Jugendschutz-PIN bleibt gesetzt, eingestellte Sperren für Inhalte ab 18 bleiben, die Jugendschutz-Seite bleibt gesperrt.
- **Keine PIN auf dem Gerät** (zum Beispiel nach einer Wiederherstellung): Der Modus fragt nicht danach. Das schließt den Ausschluss aus der Bugliste, Nr. 1.

### Verhalten auf TV

- **Startseite:** höchstens drei Reihen, zwei bis drei Kacheln je Bild, Uhr oben. Keine Seitenleiste, keine Suche.
- **Serie:** eigene Seite mit „Weiter ansehen" und einer Folgenliste, sonst nichts. **Film:** startet sofort, Zurück führt zur einfachen Startseite.
- **Fernsehen:** Links/Rechts, Hoch/Runter und die Programmtasten wechseln den Sender, OK zeigt den Sendernamen. **Film:** OK ist Pause, Links/Rechts springt, Zurück beendet.
- **Leer oder Fehler:** „Die Sender konnten nicht geladen werden" mit großem Knopf „Noch einmal versuchen".
- **Ruhe:** „Was ist neu", Update-Dialog, Sporthinweise, Genre-Anzeige und Farbtasten sind aus. Eine vom Nutzer gesetzte Erinnerung bleibt.

### Verhalten auf Telefon und Tablet

- Hochformat: eine Kachel je Zeile oder zwei nebeneinander, senkrecht scrollend statt seitlich.
- Player mit drei dauerhaft großen Knöpfen: Zurück, Pause, nächster Sender (dazu vorheriger). Doppeltippen bleibt.
- Text folgt zusätzlich der Schriftgröße des Systems.

### Was wegfällt oder verschwindet

| Heute | Vorschlag |
|---|---|
| 8 Reihen zum Ein- und Ausschalten | 3 Bereiche; „Weiterschauen" und „Filme und Serien" abschaltbar |
| Kachel- und Schriftgröße mit je 4 Stufen | eine Wahl: Groß, Sehr groß |
| Rahmenfarbe (7), Rahmendicke (4), Innenlinie, Animation, Logos | feste, kontrastreiche Darstellung; Logos bleiben als einzige Option |

### Betroffener Code außerhalb der UI

- `Boomer.kt`: Ausgang mit Rückfrage, Weg bei vergessener PIN, Schutz an/aus, Prüfung auf fehlende PIN.
- `MainActivity.kt`: eigene Serienseite statt `DetailScreen` (`:1096-1112`), globale Dialoge und Farbtasten im Modus unterdrücken (`:172-185, 1131-1150`).
- `PlayerScreen.kt:1234-1241`: Hoch, Runter und Programmtasten zum Umschalten; einfache Bedienung für Filme und Serien. **Geschützter Bereich, braucht Freigabe.** Klein halten: nur der Boomer-Zweig.
- `Parental.kt`: unverändert.

### Datenspeicherung und Migration

- **Bleibt:** `ipvio_boomer` (`on`, `custom`, `vod`, `tile`, `text`, `color`, `thick`, `inner`, `anim`, `logos`) und `ipvio_boomerlayout`. Wegfallende Optionen werden nicht mehr gelesen, aber auch nicht gelöscht.
- **Neu in `ipvio_boomer`:** `size` (0/1; fehlt der Wert, wird er aus `tile` und `text` abgeleitet) und `lock` (PIN beim Verlassen; fehlt der Wert, gilt „ja").
- **`Backup.kt` NAMES:** beide Dateien schon enthalten, neue Schlüssel reisen mit.

### Risiken

- Der Weg bei vergessener PIN schwächt den Schutz gegen versehentliches Verlassen. Er öffnet keinen Jugendschutz, erlaubt aber den Zugang zur normalen App.
- Wer sich an einzelne Rahmenfarben gewöhnt hat, verliert sie.
- Änderung an der Tastenbehandlung im Player: mit Fire-TV- und Google-TV-Fernbedienung prüfen.

### Entscheidungen

1. **Aussehen auf eine Größenwahl und Logos kürzen?** Empfehlung: ja. Das entfernt vorhandene Optionen und braucht deine Freigabe.
2. **PIN beim Verlassen:** Pflicht wie heute oder freiwillig, mit dem Weg „PIN vergessen?"? Empfehlung: freiwillig, bei bestehenden Nutzern bleibt sie an.
3. **Name:** „Boomer Mode" behalten oder freundlicher, etwa „Einfacher Modus"? Empfehlung: umbenennen, weil der Name die Zielgruppe abwertet. Intern bleibt alles gleich; der neue Text braucht Übersetzungen.

### Tests ohne Gerät

Ausgang mit PIN, ohne PIN und bei vergessener PIN; Wiederherstellung ohne PIN; Ableitung der Größe aus alten Werten; Tastenzuordnung als reine Funktion; Auswahl der drei Bereiche bei leeren Daten; welche Dialoge im Modus erlaubt sind. Screenshots von Start, Serie, Fehler und Ausgang.

---

## 4. Playlist-Import

### Kurzfassung

Nach dem Zugang fragt die App zuerst, **was** geladen werden soll (Sender, Filme, Serien), dann **welche Länder**, und lädt danach nur das, sofern der Anbieter es zulässt. Kategorien ohne erkennbares Land stehen als eigene, sichtbare Gruppe in der Liste und werden standardmäßig geladen. Während des Ladens zeigt jede Art ihren eigenen Stand, am Ende steht ein Ergebnis mit Zahlen.

### Ablauf

1. **Zugang** wie heute (Adresse, Login, Portal, Datei, Handy).
2. **Was laden?** Sender, Filme, Serien als drei große Schalter, nicht mehr unter „Erweitert". Mindestens einer bleibt an (`PlaylistModeLogic.toggle`).
3. **Welche Länder?** Liste mit Anzahl der Kategorien. „Alles laden" ist immer möglich.
4. **Einzelne Kategorien** nur auf Wunsch (heutiger Schritt 2).
5. **Laden** mit Fortschritt je Art, dann **Ergebnis**.

### Was spart Download, was filtert nur

| Quelle | Arten getrennt | Länder ausschließen |
|---|---|---|
| Xtream über Schnittstelle (Standard) | **spart wirklich:** Anfragen der abgewählten Art entfallen (neu zu bauen, `XtreamApi.write` fragt heute immer alle drei) | **spart**, wenn höchstens 60 Kategorien je Art übrig bleiben (`PER_CATEGORY_MAX`) oder gar keine; darüber wird die ganze Liste gelesen und gefiltert |
| Xtream über Listenadresse (Ersatzweg) | nur Filter, eine einzige Datei | nur Filter |
| Stalker-Portal | **spart**, eine Anfrage je Film- oder Serienkategorie entfällt (neu zu bauen, `StalkerApi.write`) | Filme und Serien: **spart**; Sender: nur Filter, sie kommen in einer Liste |
| M3U-Adresse oder Datei | nur Filter, eine einzige Datei | nur Filter |

Filtern spart auch ohne kürzeren Download Speicher und macht die App schneller. Der Text muss den Unterschied nennen, etwa: „Dieser Anbieter liefert alles in einer Datei. IPVIO behält nur deine Auswahl."

Bei Stalker sind Filme und Serien gemischt (Filmkategorien können Serien enthalten). „Nur Serien" muss deshalb auch die Filmkategorien lesen und filtern.

### Wie Länder erkannt werden

Die App liest heute in keiner Quelle ein Länderfeld. Erkannt wird aus Namen, **je Kategorie**, in dieser Reihenfolge:

| Rang | Quelle | Beispiel (erfunden) | Sicherheit |
|---|---|---|---|
| 1 | Kürzel am Anfang der Kategorie mit Trennzeichen (`\|`, `:`, `-`, `[ ]`); steht vorn eine Sammlung, zählt der zweite Teil | `DE \| Kino`, `EU \| PL \| Sport` | hoch |
| 2 | Ländername im Kategorienamen | `France Info`, `Türkiye Spor` | hoch |
| 3 | `tvg-country` im M3U-Eintrag (wird heute nicht gelesen) | `tvg-country="AT"` | hoch, aber selten; Verbreitung unbekannt |
| 4 | Kürzel im Sendernamen, nur wenn die gelesenen Sender der Kategorie übereinstimmen | `PL: Beispiel 1` | mittel |
| 5 | nichts davon | `4K Filme`, `Neuheiten` | Gruppe „Ohne erkennbares Land" |

**Land oder Sprache.** `LangTagLogic` erkennt heute **Sprachen** und fasst Länder zusammen (DE, AT und CH werden „Deutsch"). Für Länder kommt eine eigene reine Klasse `CountryTagLogic` dazu; `LangTagLogic` bleibt unverändert.

| Kürzel | Bedeutung im Vorschlag |
|---|---|
| `DE`, `AT`, `CH` | drei Länder, dazu eine Sammelzeile „Deutschsprachig" zum gemeinsamen Schalten |
| `AR`, `ARA` | Sprachraum „Arabisch", **nicht** Argentinien. Argentinien nur bei `ARG` oder ausgeschriebenem Namen |
| `EN`, `LAT` | Sprachraum „Englisch", „Lateinamerika", kein Land |
| `EU`, `EX-YU`, `Balkan`, `Skandinavien` | eigene Zeile „Sammlung", keine Aufteilung auf Länder |
| `UK` und `GB`; `US` und `USA` | je ein Land |
| `IT`, `US`, `IN`, `AL`, `NO`, `CA`, `SE`, `BE`, `MY` | nur mit eindeutigem Trennzeichen, weil es auch Wörter sind; mit bloßem Bindestrich „ohne Land" |
| `4K`, `VIP`, `24/7`, `XXX` | nie ein Land |

Unter der Liste steht: „Erkannt am Namen der Kategorie, nicht am Herkunftsland eines Films." Jede Zeile lässt sich aufklappen und zeigt ihre Kategorien. So sieht der Nutzer eine Fehlerkennung und kann sie einzeln ändern.

**Grundlage und Grenze:** Die Muster stammen aus Parser, Tests und Kommentaren im Code. Eine echte Playlist lag nicht vor und gehört nicht ins öffentliche Repo. Wie viele Kategorien tatsächlich erkannt werden, ist offen.

### „Ohne erkennbares Land"

- Feste Zeile am Anfang der Länderliste mit Anzahl, standardmäßig **an**, einzeln aufklappbar. Heute ist sie im ersten Schritt unsichtbar (`ContentChoiceScreen.kt:62`).
- Das Ergebnis nennt sie ausdrücklich: „212 Kategorien ohne erkennbares Land, geladen".

### Spätere Aktualisierungen

- Gespeichert wird die **Regel** („Land X nicht"), nicht nur die Liste der Kategorien.
- Neue Kategorie eines ausgeschlossenen Landes: bleibt draußen (heute kommt sie herein).
- Neues, bisher unbekanntes Land: wird geladen und im Ergebnis gemeldet („Neu: Portugal, 14 Kategorien") mit „Ausschließen".
- Eine einzelne Ausnahme des Nutzers gewinnt immer gegen die Länderregel.

### Fortschritt, Ergebnis, Fehler

- **Fortschritt:** drei Zeilen, je Art „wartet", „lädt, 12.400", „fertig, 18.230" oder „ausgelassen". Prozent nur bei bekannter Größe, sonst laufende Zahl. Kategorien bei Stalker als „34 von 120". Abbrechen immer erreichbar.
- **Ergebnis:** geladen je Art, ausgelassen je Grund (Art, Land, Sprachfilter), Gruppe ohne Land, Dauer. Knöpfe „Fertig" und „Auswahl ändern". Die Zahlen liefert zum Teil schon `PlaylistStore.reportLoad`, heute nur für die Diagnose.
- **Fehler:** Die vorhandenen Texte bleiben. Ergänzt werden Ursache, Folge und Knopf:

| Fall | Text (neu, Arbeitstitel) | Knöpfe |
|---|---|---|
| Login abgelehnt | „Der Anbieter hat die Anmeldung abgelehnt. Prüfe Benutzername, Passwort und ob dein Abo noch läuft." | Daten ändern |
| Keine Verbindung | „Der Anbieter ist nicht erreichbar." | Erneut versuchen, Andere Adresse |
| Eine Art fehlt | „Sender und Serien sind da, die Filmliste kam nicht an." | Filme erneut laden, Ohne Filme weiter |
| Auswahl ergibt nichts | „Mit dieser Auswahl bleibt nichts übrig." | Auswahl ändern |
| Aktualisierung gescheitert | „Deine bisherige Liste bleibt erhalten." | Erneut versuchen |

### Verhalten auf TV

- Je Schritt ein Bildschirm, Startfokus auf „Weiter". Länder als zwei bis drei Spalten mit großer Schrift. Auswahl am Handy per QR-Code bleibt.
- Verlässt der Nutzer die Seite, bleibt ein kleiner Stand sichtbar. Ob der erste Import heute dabei weiterläuft, ist beim Bau zu prüfen.

### Verhalten auf Telefon und Tablet

- Eine Spalte, Schalter mindestens 48 dp hoch, „Weiter" fest unten über der Tastatur. Drehen verliert keine Auswahl.
- Tablet quer: Länder links, Kategorien des gewählten Landes rechts.

### Betroffener Code außerhalb der UI

Der größte Eingriff der vier. Er berührt den **geschützten IPTV-Kern** (`CLAUDE.md` §5 und §6) und braucht deine ausdrückliche Freigabe.

| Datei | Änderung |
|---|---|
| neu `CountryTagLogic.kt` | reine Erkennung, ohne Android |
| neu `ImportProgressLogic.kt` | Stand je Art und Ergebnis |
| `XtreamApi.kt` | `write` und `streamKind`: Arten überspringen, Zähler melden; `categoryChoices`: gleicher Name bei Sendern und Filmen getrennt führen |
| `StalkerApi.kt` | `write`: Arten und Kategorien überspringen; „keine Sender geliefert" nicht melden, wenn Sender abgewählt sind |
| `PlaylistStore.kt` | `download`, `downloadAsking`, `askWith`, `chosenCut`, `buildStreamed`, `reportLoad`; `vodViaApi` und `missesCategories` dürfen gewollt Fehlendes nicht als unvollständig werten |
| `Models.kt` | `scanCategories`: Art wie `classify` bestimmen (Bugliste Nr. 5), optional `tvg-country` |
| `ContentChoiceLogic.kt`, `ContentChoiceStore.kt` | Länderregel plus Ausnahmen |
| `PlaylistMode.kt` | Kennzeichen, ob die Art wirklich nicht geladen wird |
| `PhoneImport.kt` | Handy-Auswahl um Länder erweitern; Routen `/r` und `/b/CODE` bleiben |

Vorgeschlagene Reihenfolge in getrennten Commits: (a) Fortschritt und Ergebnis, (b) Arten getrennt laden, (c) Länder, (d) einzelne Art nachladen.

### Datenspeicherung und Migration

- **Bleibt:** `ipvio_plmode` (`m_`, `t_`), `ipvio` mit `pl_choice_<hash>`, `pl_choice_<hash>_only` und Datei `pl_choice_<hash>.cats`, `ipvio_lang`, `ipvio_ignored`.
- **Neu in `ipvio`:** `pl_country_<hash>` (Version, ausgeschlossene Länder, „ohne Land" ja/nein, gesehene Länder). **Neu in `ipvio_plmode`:** `s_<hash>` (abgewählte Arten nicht herunterladen).
- **Bestehende Playlists:** Ohne die neuen Schlüssel läuft alles wie heute, ohne Rückfrage und ohne erneutes Laden. Die neue Auswahl ist über „Inhalte wählen" erreichbar.
- **Zwischenspeicher:** Die Auswahl steckt schon als `~cut:<id>` und Art-Codes im Cache-Schlüssel. Eine geänderte Auswahl liest neu ein, das ist gewollt.
- **Wieder einschalten:** War eine Art nicht heruntergeladen, muss sie neu geladen werden. Das sagt der Knopf vorher.
- **`Backup.kt` NAMES:** keine Änderung nötig. `ipvio` und `ipvio_plmode` sind heute nicht enthalten, Auswahl und Art reisen also nicht mit.

### Risiken

- Zählungen „vollständig oder abgeschnitten" (`missingCategories`) könnten bei bewusst kleiner Auswahl falsch auslösen und alles neu laden. Wichtigster Testfall.
- Falsch erkannte Länder. Gegenmittel: im Zweifel „ohne Land", sichtbar, aufklappbar.
- Fällt eine Art aus, scheitert heute der ganze Import und die alte Liste bleibt. Teilweise laden ändert diese Zusage; bei Aktualisierungen bleibt für die fehlende Art der alte Stand Pflicht.
- Viele Einzelanfragen je Kategorie können Anbieter mit engen Grenzen stören. Die Begrenzung auf 60 und die Zahl paralleler Anfragen bleiben.

### Entscheidungen

1. **Eingriff in den IPTV-Kern** im beschriebenen Umfang freigeben? Empfehlung: ja, in den vier Schritten oben. Ohne (b) wäre „getrennt laden" nur ein Filter.
2. **Neues, unbekanntes Land bei einer Aktualisierung:** laden und melden, oder draußen lassen? Empfehlung: laden und melden, nichts verschwindet still.
3. **Auswahl künftig in Sicherung und Übertragung mitnehmen?** Empfehlung: ja, als zusätzliche, optionale Felder je Playlist. Ältere Versionen ignorieren sie.

### Tests ohne Gerät

Länder-Erkennung mit erfundenen Namen (alle Zeilen der Tabellen), Regel plus Ausnahmen über mehrere Aktualisierungen, Playlist ohne neue Schlüssel verhält sich wie heute, Arten überspringen gegen einen lokalen Testserver (Vorbild `XtreamPipeTest`, `ContentChoiceLoadTest`), kein Fehlalarm „unvollständig", Zahlen im Ergebnis, `scanCategories` gleich `classify`. Echte Anbieter und Ladezeiten nur beim Nutzer.

---

## 5. Schnellmenü auf passenden Bildschirmen (Wunsch des Nutzers an STOP 1)

### Kurzfassung

Der Sports Hub hat einen Knopf, der rechts ein Menü mit den wichtigsten Einstellungen dieses Bildschirms öffnet. Das bewährt sich laut Nutzer sehr gut und wird zum festen Muster der App. Es löst einen Teil von Problem 4 (unsichtbare Aktionen), 5 (Player-Menü) und 10 (verstreute Einstellungen).

### Was es heute gibt

Zwei fast gleich gebaute Fassungen: `SportQuick.kt` (Sports Hub) und `CatQuick.kt` (Kategorien von Filmen und Serien). Gemeinsam: 352,5 dp breites Panel rechts, abgedunkelter Hintergrund, Fokus auf der ersten Zeile, Zurück schließt, letzte Zeile führt zu allen Einstellungen. Bausteine `QuickRow`, `QuickSwitchRow`, `QuickSelectRow`. Das Verhalten bleibt, das Aussehen wird neu.

### Regeln

1. **Nur, was diesen Bildschirm betrifft**, und nur Einstellungen, die es schon gibt. Keine neuen Funktionen, keine neuen Schlüssel.
2. **Höchstens sieben Zeilen**, die letzte führt immer zur passenden Einstellungsseite.
3. **Wirkt sofort.** Der Bildschirm dahinter bleibt sichtbar.
4. **Immer derselbe Knopf an derselben Stelle:** letztes Element der Kopfzeile, mit Beschriftung für Bildschirmleser.
5. **TV:** Panel rechts, Zurück schließt, der Fokus kehrt auf den Knopf zurück. **Telefon:** Blatt von unten. **Tablet:** Panel rechts.
6. **Einstellungen und Aktionen trennen.** Aktionen zu einem Titel oder Sender (Favorit, Gesehen) gehören ins Kontextmenü, nicht hierher.

### Wo es passt

Die Zeilen sind Vorschläge und werden beim Bau des Bildschirms gegen die vorhandenen Einstellungen geprüft.

| Bildschirm | Mögliche Zeilen |
|---|---|
| Startseite | Startseite anpassen, Vorschau, Schrift- und Anzeigegröße |
| Live TV | Sortierung, Ansicht, Vorschau, Playlist |
| TV-Guide | Kategorie, Darstellung, Playlist |
| Filme, Serien, Kategorien | Sortierung, Quelle, Ansicht, Spalten (vorhanden, `CatQuick.kt`) |
| Sports Hub | wie heute (`SportQuick.kt`) |
| Player | die häufigsten Einstellungen (Ton, Untertitel, Bildformat), Seltenes unter „Mehr" |

**Bewusst nicht:** Detailseite (hat ein „Mehr" für Aktionen), Suche, Einstellungen selbst, Boomer-Modus (soll weniger Auswahl zeigen).

### Betroffener Code und Risiken

- Nur UI. Die vorhandenen Setter werden aufgerufen, gespeichert wird wie heute.
- Risiko: Das Menü wird zur Rumpelkammer. Gegenmittel sind Regel 1 und 2.
- Im Player darf es keine zweite Bedienung neben den vorhandenen Panels werden, es ersetzt deren oberste Ebene.
