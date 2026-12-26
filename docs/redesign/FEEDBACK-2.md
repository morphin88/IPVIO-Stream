# Rückmeldung nach dem zweiten Gerätetest (22.12.2026) und Plan

Der Nutzer hat F1 bis F13 am Fernseher getestet und ist „recht happy". Diese Punkte sind bestellt und freigegeben. **Alle Aufgaben laufen gleichzeitig**, jede in einer eigenen Session (Sonnet, Aufwand mittel, nie Opus), ohne Rückfragen. Kein PR, kein Merge nach oder von `dev` und `main`, kein Release.

Es gelten die Grundregeln und der „Ablauf je Aufgabe" aus `FEEDBACK-1.md`. Wo diese Datei etwas anderes sagt, gilt diese.

## Parallelbetrieb

- Nur die Dateien des eigenen Gebiets ändern. Gemeinsame Teile (`KeyLook.kt`, `Ui.kt`, `Components.kt`) nur klein und ohne Umbenennen.
- Neue Übersetzungen in eine eigene Datei `DictT47x.kt`. Aufgaben- und Registernummern sind fest vergeben (Tabelle).
- Vor jedem Push `git fetch origin redesign` und `git merge origin/redesign`. Kein Rebase, kein Force-Push. Konflikte in CHANGELOG, Register, STATUS und hier: beide Seiten behalten. Nach dem letzten Merge Tests und Build noch einmal laufen lassen.
- `TESTLISTE.md` ändert niemand, das macht die Haupt-Session.

| Aufgabe | Gebiet | Task | Register |
|---|---|---|---|
| G1 | Discover | T-470 | B-570 bis B-574 |
| G2 | Filmplayer | T-471 | B-575 bis B-579 |
| G3 | Live TV und TV-Guide | T-472 | B-580 bis B-584 |
| G4 | Sports Hub, Sender | T-473 | B-585 bis B-589 |
| G5 | Filter, Kinoansicht, Film- und Seriendetail | T-474 | B-590 bis B-594 |
| G6 | Einstellungen | T-475 | B-595 bis B-599 |
| G7 | Seitenleiste, Suche, Playlist mit dem Handy | T-476 | B-600 bis B-604 |
| G8 | Einstellungssuche in allen Sprachen | T-477 | B-605 bis B-609 |
| G9 | Downloads automatisch löschen | T-478 | B-610 bis B-614 |

## G1 Discover: kaputte Anzeige und Absturz
- [x] Nach dem Abspielen des Trailers und dann Zurück liegen mehrere Seiten übereinander (Ergebnisse, Fragen 3 und 4 gleichzeitig). Passiert nur nach dem Trailer. (T-470: Ursache im Bildwerkzeug nachgestellt und behoben, nicht am Gerät.)
- [ ] Geht man weiter zurück bis zur Seite „Los geht's", stürzt die App ab. (T-470: hier nicht nachstellbar, ohne Absturz durchgespielt. Mögliche Ursache abgesichert, Diagnose ergänzt. Am Gerät prüfen; bei erneutem Absturz „Letzter Absturz" in der Diagnose ablesen.)

## G2 Filmplayer
- [x] Hauptknöpfe (Zurück, Spulen, Pause, Weiter) genau in die Mitte, die Einstellungsknöpfe rechtsbündig.
- [x] Knöpfe viel zu groß: etwa 30 bis 40 % kleiner.

(G2: T-471, gebaut und im Bild geprüft, nicht am Gerät. Auf schmalen Handys, und bei Archivsendungen auch auf breiteren, stehen die rechten Knöpfe in einer eigenen Zeile darunter.)

## G3 Live TV und TV-Guide
- [x] Rechts unter der Vorschau stehen die beiden Karten der nächsten Sendungen nebeneinander. Neu: untereinander, über die ganze Breite, dadurch mehr kommende Sendungen. (Gebaut und im Bild geprüft, nicht am Gerät. T-472.)
- [x] Scrollen in Live TV und TV-Guide ist nicht ganz flüssig. Unnötige Arbeit beim Scrollen suchen und beheben. (Gesucht und gezählt: in der Senderliste behoben, im Guide nur Kleinigkeit. **Ob es sich flüssiger anfühlt, ist nicht gemessen.** T-472.)

## G4 Sports Hub, Reiter Sender
- [x] Dasselbe Spiel steht unter den kommenden Sendungen siebenmal, einmal je Sender. Neu: jedes Spiel einmal mit Anzahl der Sender, OK zeigt die Sender zur Auswahl.
- [x] Im Reiter Sender nach einem Spiel suchen können und dessen Sender bekommen.

## G5 Filter, Kinoansicht, Detailseiten
- [x] Filter Bewertung: kein eigenes Fenster, wieder die Auswahlliste wie vor F4. Das Jahresfenster bleibt.
- [x] Kinoansicht: Mit Hoch kommt man nicht zu den Filtern, der Cursor springt immer auf die Schnelleinstellungen. Den Knopf der Schnelleinstellungen in dieselbe Zeile wie die Filter setzen.
- [x] Film- und Seriendetail: Die schwarzen Knöpfe sind die wichtigsten und stehen zusammen, direkt nach Abspielen.
- [x] Serie: Die markierte Folge wird ohne Animation sofort groß.

(G5: T-474, im Bild und mit Tasten im Bildwerkzeug geprüft, nicht am Gerät. Ob es auf dem Gerät ruhig wirkt, kann nur der Gerätetest zeigen.)

## G6 Einstellungen
- [x] API-Schlüssel: Man sieht nicht sicher, welcher Text zu welchem Feld gehört. Klar trennen, etwa mit Linien.
- [x] Allgemein und alle anderen Unterseiten: Erklärtext gehört in den Behälter der Einstellung, nicht darunter ins Leere.
- [x] Übersicht: Die Kacheln der untersten Reihe sind kleiner als die anderen. Alle gleich groß. Für „Alles zurücksetzen", „Spenden" und „Über" eine passende Stelle finden.
- [x] Suche in den Einstellungen: Mit Zurück oder einer X-Taste kommt man wieder zur normalen Übersicht, ohne den Text zu löschen oder die Seite zu wechseln.

(G6: gebaut und im Bild geprüft, nicht am Gerät. T-475.)

## G7 Seitenleiste, Suche, Playlist mit dem Handy
- [x] Seitenleiste: Die Einträge sind nach oben gerutscht. Senkrecht zentrieren.
- [x] Downloads im Menü ab Werk an.
- [ ] Nachtrag: „Downloads erscheint nicht, wenn ich einen starte, und eingeschaltet im Menü sehe ich trotzdem keine Downloads.“ (Zwei Ursachen behoben: Menü-Sperre und unbekannte Downloads nach einem Neustart, T-476. Am Gerät offen, ob ein gestarteter Download wirklich lädt.)
- [ ] Download gestartet, Eintrag bleibt weg: Weg vom Knopf bis zum Speicher prüfen, Seite mit allen Zuständen, klare Meldung bei Fehlern, Bestätigung beim Start. (Gebaut und auf dem Baurechner mit der echten Engine geprüft, T-476: Knöpfe legen an; gescheiterte Downloads verschwanden von der Seite, jetzt nicht mehr. Am Gerät offen.)
- [x] Suche: Nach X (Text löschen) springt der Cursor in die Seitenleiste. Er soll auf X stehen bleiben.
- [x] „Playlist mit dem Handy bearbeiten" zeigt keinen QR-Code.

(G7: gebaut und im Bild geprüft, nicht am Gerät. T-476.)

## G8 Einstellungssuche in allen Sprachen
- [x] Die Suche in den Einstellungen vergleicht nur deutsche Namen und Stichwörter. Sie soll in jeder Sprache der App finden, was auf dem Bildschirm steht (auf Englisch zum Beispiel „Card size"). Vom Nutzer nach dem Fund in G6 freigegeben.

(G8: gebaut, als JVM-Test über alle 16 Sprachen und im Bild geprüft, nicht am Gerät. T-477.)

## G9 Downloads automatisch löschen
- [x] „Automatisch löschen" löscht vermutlich nie etwas, weil fertige Downloads in der geprüften Liste fehlen (auch in `dev`). Reparieren, sodass fertige Downloads nach der eingestellten Regel gelöscht werden. Vom Nutzer freigegeben („Automatisch löschen Downloads reparieren pls"). (T-478: repariert, mit der echten Engine auf dem Baurechner geprüft, nicht am Gerät. Eine früher gesetzte Einstellung löscht nach dem Update wirklich.)

## Kein Fehler der App
- Google Drive fehlt in der Sicherung nur in der Testversion der Cloud: Dort gibt es keine Google-Zugangsdaten (`secrets.properties`). Im Bau des Nutzers ist der Reiter da.
