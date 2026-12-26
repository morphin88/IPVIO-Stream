# Nachtlauf: Anleitung für jede Arbeits-Session

> **Seit 22.12.2026 gilt zuerst `FEEDBACK-1.md`** (Rückmeldung nach dem ersten Gerätetest): neue Grundregeln für Fokus, Glas, Laden und Knopffarben, neue Aufgaben F1 bis F14.

Stand 21.12.2026. Jede Seite bekommt eine eigene Session. Diese Datei enthält alles, was eine Session braucht. Reihenfolge und Haken stehen in `STATUS.md`, Abschnitt „Nachtauftrag".

## Lesen, in dieser Reihenfolge

1. `CLAUDE.md`
2. diese Datei
3. `STATUS.md`: Abschnitte „Nachtauftrag", „Antworten aus Runde 1", Runde 2, Runde 3 und Phase 4
4. das eigene Paket unten, dazu die genannten Stellen in `FUNCTIONAL_PROPOSALS.md` und `docs/DESIGN.md` (Abschnitt 3, Key-Look)
5. als Vorlage den fertigen Umbau: `KeyLook.kt`, `DetailScreen.kt`, `docs/tasks/T-385-key-look-detail-pages.md`

`BRIEF.md` nur bei Bedarf. Wo er dem Nachtauftrag widerspricht, gilt der Nachtauftrag.

## Was der Nutzer will

- **Der Aufbau der Seiten bleibt.** Neu wird jedes Element: Knöpfe, Karten, Zeilen, Deckkraft, Ränder, Schatten, Fokus. Ausnahmen, bei denen auch Aufbau und Bedienung besser werden sollen: Appearance-Einstellungen, Einfacher Modus, Sports Hub (freigegebene Vorschläge).
- Nebenknöpfe zeigen **nur das Symbol**, der Text erscheint darunter, sobald der Cursor darauf steht. Auf dem Handy bleibt der Text stehen, dort gibt es keinen Cursor.
- Auf dem Fokus bleibt **heller Text hell**. Dunkle Schrift auf dem Fokus fand er schwer lesbar.
- **Schwache Geräte** bekommen auf jeder Seite eine schlichte, speichersparende Fassung.
- Impeccable durchgehend benutzen: `critique`, `audit`, `polish` und was sonst passt.
- Er ist nicht da. **Nie auf eine Antwort warten**, keine Rückfrage-Dialoge. Offene Fragen nach Empfehlung entscheiden und in `STATUS.md` festhalten.

## Regeln der neuen Elemente

- Alle Seiten haben den neuen Look, einen Umschalter gibt es seit T-395 nicht mehr. Neue Seiten nehmen die Bausteine aus `KeyLook.kt`.
- **Fokus:** `focusColors()` = tiefe Akzentfläche, Text hell. Hauptknopf behält den Akzent und bekommt den weißen Ring. Bilder behalten den weißen Rahmen, in Filmreihen wird der Rest dunkler (nicht auf schwachen Geräten).
- **Knöpfe:** `KeyButton`. Aktionen gefüllt, Schalter mit Umriss, 9 dp Ecken (`DS.RadiusKey`).
- **Flächen:** deckende Zeilen, Haarlinie nur bei Glas und Fenstern, Schatten nur auf dem Fokus.
- **Sender:** 15.6 für normale und große Zeilen, 15.9 für kleine (`channel_row_size`), feste Zeilenhöhe.
- Alle weiteren Nummern stehen in der Tabelle in `STATUS.md`; so sehen sie aus: `elements.html`, `elements-2.html`, `elements-3.html`.
- Farben und Maße nur aus `DS`, `Look`, `ThemeMath`, `dpx`/`spx`. Keine festen Farben im Bildschirmcode.
- **Schwaches Gerät:** `DevicePerf.reduceVisuals`. Keine großen Hintergrundbilder und keine Verläufe darüber, kleinere Bildgrößen (`leanImage`), keine Schatten, keine Bewegung, kein Weichzeichnen. Farben, Abstände und Fokus bleiben gleich.

## Grenzen

- Nur Darstellung. Funktionen, Daten, Wiedergabe und gespeicherte Schlüssel bleiben. Keine Funktion fällt weg, außer sie ist in `FUNCTIONAL_PROPOSALS.md` ausdrücklich freigegeben.
- Geschützt laut `CLAUDE.md` Abschnitt 5: SharedPreferences-Namen und -Schlüssel, Dateinamen, Backup-Schlüssel, Manifest-Komponenten, Handy-Routen, deutsche Übersetzungsschlüssel, Player- und IPTV-Kern.
- Neue Texte: deutscher Schlüssel im Wörterbuch, übersetzt in alle vorhandenen Sprachen.
- Keine neuen Abhängigkeiten, kein Eingriff in Gradle oder CI. Roborazzi läuft nur in der Wegwerfkopie von `tools/shots.sh`.
- Das Repo ist öffentlich: keine echten Playlists, Zugangsdaten oder Tokens, nur erfundene Sender und Titel.
- Deutsch nur in `docs/redesign/` und in den Wörterbüchern. Alles andere (Code, Commits, CHANGELOG, Register, Aufgabendateien) ist englisch, ohne deutsche Oberflächentexte.
- Nur nach `redesign` pushen. **Kein PR, kein Merge nach `dev` oder `main`, kein Release, kein Force-Push.**
- Keine Subagenten, außer für eine große, klar getrennte Lesefrage. Sparsam arbeiten.
- `overdrive` ist gesperrt. Kein Modell nutzen, das extra abgerechnet wird.

## Werkzeuge

```
docs/redesign/tools/setup.sh                                  # einmal pro Container: JDK 25 und Android SDK
export ANDROID_HOME=/opt/android-sdk
./gradlew testDebugUnitTest                                   # alle Tests
./gradlew assembleDebug                                       # Build
docs/redesign/tools/shots.sh OUT.png '*ShotMovieTest *AppHomeTest' m0 m3 home0 home1
```

- `shots.sh` zeichnet die echte App mit Beispieldaten in einer Kopie unter `/tmp/ipvio-shots`. `DetailShotTest.kt.txt` zeichnet eine einzelne Seite, `AppShotTest.kt.txt` die ganze App im Demo-Modus mit Tastendrücken. Für eine neue Seite eine Klasse nach demselben Muster in `/tmp/ipvio-shots/extra/*.kt` legen; was andere brauchen können, nach `docs/redesign/tools/` übernehmen.
- Endet ein Bilderlauf nach 100 s mit „SHOT gave up", kommt die Seite nicht zur Ruhe; die Bilder bis dahin sind da, die Zeilen „SHOT stack" in `/tmp/ipvio-shots/copy/app/build/test-results` zeigen, wo sie hängt. Der frühere Fall (Startseite, zweiter Druck nach unten) war ein **Fehler des Werkzeugs, nicht der App**: Robolectric gab Frame auf Frame aus, ohne dazwischen ein Layout zu rechnen; das Nachscrollen arbeitete mit veralteten Positionen und pendelte. Seit T-386 hält das Werkzeug den Choreographer an, `home3` wird gezeichnet und die Seite steht danach still.
- `AppShotTest.kt.txt` füllt die Demo-Titel mit erfundenen Bildern und Programm; `weak = true` zeichnet das schwache Gerät. Der erste Druck nach rechts führt aus der Seitenleiste in die Seite.
- Der erste Lauf in einem neuen Container dauert länger als die 400 s der Zeitgrenze, weil Gradle alles lädt; einfach noch einmal starten.
- **Keine Bilder für den Nutzer** (sein Wunsch: Tokens sparen, er sieht die App beim Installieren). Bilder dienen nur der eigenen Kontrolle: je Seite ein bis zwei Bögen mit Ruhezustand, Fokus, schwachem Gerät und Handy quer (850×392). Keine Galerien, keine Vorher-Nachher-Seiten.
- Ein Bild ist kein Gerätetest. Fire TV und Handy prüft der Nutzer.

## Ablauf eines Pakets

1. `git fetch origin redesign && git checkout redesign && git pull --ff-only`, dann `setup.sh`.
2. Aufgabendatei `docs/tasks/T-NNN-…md` mit der nächsten freien Nummer anlegen.
3. `impeccable critique` der Seite: Was ist schlecht?
4. Umbauen, in kleinen Commits.
5. Einen Kontrollbogen ansehen und Fehler beheben.
6. `impeccable audit`, dann `impeccable polish`; Befunde beheben.
7. Prüfen: `testDebugUnitTest`, `assembleDebug`, `.claude/scripts/behaviour-check.sh`, `.claude/scripts/ui-check.sh`. Im Register fehlten schon vor dem Umbau 3 Marker (`Mem.kt`, `LiveRecoverLogic.kt`, `PlayerScreen.kt`); seit T-395 sind es 0.
8. Doku: `CHANGELOG.md`, `docs/BEHAVIOUR-REGISTER.md`, Aufgabendatei, `docs/DESIGN.md` bei neuen Regeln, Haken und kurze Notiz in `STATUS.md` samt Impeccable-Tabelle.
9. Pushen nach `redesign`. Wird der Push abgelehnt: holen, mergen, erneut pushen.
10. Kurz melden: was geändert ist, welche Prüfungen liefen und mit welchem Ergebnis, was offen oder ungeprüft ist, welche Schritte am Gerät zu testen sind.

Wird ein Paket nicht ganz fertig: Der Branch muss trotzdem bauen und die Tests bestehen. Was fehlt, steht in `STATUS.md`.

## Pakete

### 2 Startseite, Filme und Serien, Live TV
`HomeScreen.kt`, `HomeParts.kt`, `Sidebar.kt`, `BrowseScreen.kt`, `CategoriesScreen.kt`, `LiveTab.kt`, `ViewLive.kt`. Aufbau bleibt. `FUNCTIONAL_PROPOSALS.md` Abschnitt 2 gilt nur, soweit er den Aufbau nicht ändert. Senderzeilen 15.6 und 15.9. Kategorie- und Fokusgedächtnis dürfen sich nicht ändern (Register).

### 3 Schnelleinstellungen als Sidebar
`FUNCTIONAL_PROPOSALS.md` Abschnitt 5. Vorlagen: `SportQuick.kt`, `CatQuick.kt`, `HomeQuickMenu.kt`. Ein gemeinsames Panel rechts, dann auf Startseite, Live TV und TV-Guide einbauen. Nur vorhandene Einstellungen, höchstens sieben Zeilen, wirkt sofort, Zurück schließt und gibt den Fokus an den Knopf zurück.

### 4 Einstellungen, vor allem Appearance
`SettingsHub.kt` (Gruppe mit den Kacheln 2, 3, 17, 4), `ViewSettings.kt`, `DesignPreview.kt`, `HomeLayout.kt`, `SettingsTabs.kt`. Der Nutzer findet diese Seiten „alle echt schlecht gemacht" und wünscht eine sinnvolle Logik und UX. Erst `critique` und eine kurze Neuordnung in `docs/redesign/` schreiben (welche Einstellung wo, warum), dann bauen. Vorgaben: Die Live-Vorschau für Änderungen am Home Screen funktioniert so nicht gut; er schlägt eine **Seitenleiste** vor: Einstellungen in der Leiste, daneben groß die Startseite, die sich sofort ändert. Dasselbe Muster für Ansicht und Farben prüfen. **Keine Einstellung fällt weg**, gespeicherte Schlüssel und die Einstellungssuche bleiben. Danach die übrigen Einstellungsseiten auf die neuen Elemente umstellen.

### 5 Einfacher Modus
`Boomer.kt`, `FUNCTIONAL_PROPOSALS.md` Abschnitt 3 (freigegeben, auch die Kürzung der Optionen). Zuerst `origin/fix/boomer-restore-lockout` (T-384) in `redesign` mergen; B-441 ist nicht am Gerät getestet. Große Flächen, wenig Auswahl, gut lesbar aus drei Metern.

### 6 Sports Hub
`Sport*.kt`, `FUNCTIONAL_PROPOSALS.md` Abschnitt 1. Das Schnellmenü bleibt, wie es ist, und bekommt das gemeinsame Panel aus Paket 3.

### 7a Suche, TV-Guide, Dialoge, Laden, PIN, kleine Seiten (erledigt, T-391)
Siehe `STATUS.md`, Abschnitt T-391.

### 7b Ersteinrichtung und Playlist-Import (erledigt, T-392)
`AddPlaylistScreen.kt`, `AddPlaylistRestoreUi.kt`, `ListImportUi.kt`, `ContentChoiceScreen.kt`, `LangPicker` in `LoadingOverlay.kt`, `DiscoverSetupStep`, der leise Einstieg in den Einfachen Modus. `FUNCTIONAL_PROPOSALS.md` Abschnitt 4; Parser und Quellen bleiben unberührt.

### 8 Player-Leiste
`PlayerControls.kt`, `PlayerPanels.kt`, `PlayerSettingsPanels.kt`, `PlayerOverlays.kt`, `PlayerTheme.kt`. Nur das Aussehen und die oberste Menüebene. Wiedergabe, Puffer, Tastenlogik und `PlayerScreen.kt` außerhalb der Darstellung nicht anfassen.

### 8b Handy und Tablet
Der neue Look gilt bisher nur am TV. Auf dem Handy stehen noch alte Formen nebeneinander (Startseite: runde Taste neben eckiger). Alle Seiten im Querformat (850×392) und auf dem Tablet auf dieselben Formen, Farben, Ränder und Flächen umstellen. Text auf den Knöpfen bleibt, Tippflächen mindestens 48 dp, gedrückter Zustand statt Fokus, kein Hochformat erzwingen, Querformat bleibt Standard. Danach braucht `LocalKeyLook` nur noch die Frage „Text oder Symbol".

### 9 Gesamtprüfung
Erledigt: 9a (Aufräumen, Code-Prüfung, T-395) und 9b (ansehen, `audit`, `polish`, `TESTLISTE.md`, T-396), siehe `STATUS.md`.
Jede Seite noch einmal ansehen: Passen alle zusammen? `impeccable audit` und `polish` über die ganze App, `/code-review` über den Unterschied zu `dev`, Befunde beheben. Alle Tests, Build, Registerprüfung. `dev` in `redesign` mergen, falls `dev` weiter ist. Danach `docs/redesign/TESTLISTE.md` schreiben: kurze Schritte für Fire TV und Handy, das Wichtigste zuerst, dazu eine ehrliche Liste dessen, was offen oder ungeprüft ist.
