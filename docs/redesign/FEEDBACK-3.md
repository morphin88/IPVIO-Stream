# Feedback-Runde 3 (H1 bis H11)

Stand 23.12.2026. Grundlage: Test des Nutzers mit einem eigenen Bau aus `dev` auf dem Emulator. Alles, was der Nutzer nicht kommentiert hat, gilt als geprüft und in Ordnung.

## Regeln
- Es gelten die Grundregeln und der "Ablauf je Aufgabe" aus `FEEDBACK-1.md`, dazu `docs/DESIGN.md` (bindend, Skill `/ui-system`) und CLAUDE.md. Jede Aufgabe läuft in einer eigenen Session, alle gleichzeitig, jede für sich.
- **Parallelbetrieb:** eigener Klon, kleine Commits, vor jedem Push `git fetch origin redesign` und mergen (kein Rebase, kein Force-Push). Konflikte in Register, CHANGELOG und Wörterbüchern: beide Seiten behalten. Danach die Prüfungen noch einmal.
- **Feste Nummern**, damit nichts doppelt vergeben wird: Aufgabendatei `docs/tasks/T-49x-…`, Registernummern aus dem eigenen Zehnerblock, eigene Wörterbuchdatei `DictT49x.kt` für neue Texte.
- Gespeicherte Daten bleiben lesbar: Namen, Schlüssel und Dateien nicht umbenennen, alte Werte weiter lesen.
- Push nur nach `redesign`. Nichts nach `dev` oder `main`, kein Pull Request.
- Das Repo ist öffentlich: keine Adressen, Namen oder Zugangsdaten aus einer echten Playlist.

| Aufgabe | Thema | Task | Register |
|---|---|---|---|
| H1 | Sports Hub: Absturz, mehrere Sender je Spiel, Senderauswahl | T-490 | B-640 bis B-649 |
| H2 | Fokus bei zwei Knöpfen | T-491 | B-650 bis B-659 |
| H3 | Einstellungen: Downloads, Updates, API-Schlüssel löschen | T-492 | B-660 bis B-669 |
| H4 | Simple Mode, Autostart, Google Drive | T-493 | B-670 bis B-679 |
| H5 | Seite "Deine Playlist ist da" entfernen | T-494 | B-680 bis B-689 |
| H6 | Hinweistexte im Player | T-495 | B-690 bis B-699 |
| H7 | Kinoansicht: Serien im neuen Aufbau | T-496 | B-700 bis B-709 |
| H8 | Mehr fertige Designs | T-497 | B-710 bis B-719 |
| H9 | Startseite rechnet beim Laden der Smart Collections dauernd neu | T-498 | B-720 bis B-729 |
| H10 | Kein Release ohne Google-Zugangsdaten | T-499 | B-730 bis B-739 |
| H11 | Fokus der runden Tasten im Player (Nachtrag zu H2) | T-500 | B-740 bis B-749 |
| H12 | Kopfzeile: runde Pille | T-501 | B-750 bis B-759 |
| H13 | Handy als Tastatur für Eingabefelder am TV | T-502 | B-760 bis B-769 |
| H14 | API-Schlüssel lesbar, Hinweis bei Teams weg | T-503 | B-770 bis B-779 |
| H15 | Textgröße "Sehr groß" schneidet ab | T-504 | B-780 bis B-789 |
| H16 | Kategorien: Titel-Sortierung auch in der Liste | T-507 | B-787 bis B-796 |

## H1 Sports Hub
- [x] Absturz beim Öffnen (IllegalArgumentException). Wahrscheinliche Ursache: `HubNewsRow` nimmt Liga und Schlagzeile als Schlüssel, eine doppelte Schlagzeile stürzt ab.
- [x] Der Absturzbericht nennt bei optimierten Bauten nur "r8-map-id…": Klasse und Methode mit aufnehmen.
- [x] Mehrere Sender je Spiel zuordnen; ein zweiter ersetzt den ersten nicht mehr.
- [x] Senderauswahl: Suche und mehr Angaben je Sender (laufende Sendung, Zeit, Kategorie).
- [x] Öffnen dauert länger als sonst: prüfen.

(H1: gebaut, mit Tests und im Bild geprüft, nicht am Gerät. Öffnen: Verbesserung nur an nachgebauten Daten gemessen. T-490.)

## H2 Fokus bei zwei Knöpfen
- [x] Weiß (Cursor) und Grün (Hauptknopf) stehen nebeneinander, man weiß nicht, wo man ist. App-weit lösen.

(H2: gebaut und im Bild geprüft, T-491, B-650. Nicht am Gerät. Der Player ist als geschützter Bereich unverändert.)

## H3 Einstellungen
- [x] Eigener Punkt "Downloads" (bisher in Speicher versteckt).
- [x] Eigener Punkt "Updates" (bisher in Über IPVIO Stream versteckt).
- [x] API-Schlüssel: je Feld ein rotes X zum Löschen, mit Bestätigung.

(H3: gebaut und im Bild geprüft, T-492. Nicht am Gerät.)

## H4 Simple Mode, Autostart, Google Drive
- [x] "Boomer Mode" überall in "Simple Mode" umbenennen.
- [x] Autostart: Der Knopf für die Berechtigung tut auf dem Emulator nichts. (T-493. Vom Nutzer bestätigt, 23.12.: Die Einstellung öffnet sich.)
- [x] Sicherung: Google Drive fehlt in Bauten ohne Zugangsdaten ohne jede Erklärung.

(H4: gebaut und im Bild geprüft, T-493. Nicht am Gerät.)

## H5 Playlist
- [x] Seite "Deine Playlist ist da" entfernen; nach dem Einlesen geht es direkt in die App. (T-494, B-680; nicht am Gerät getestet)

## H6 Player
- [x] Hinweistexte (OK halten usw.) nicht mehr unter den Knöpfen, sondern links in der Ecke. (Gebaut und im Bild geprüft, T-495. Nicht am Gerät.)

## H7 Kinoansicht
- [x] Serien zeigen dort noch die alte Serienansicht.

(H7: T-496, gebaut und im Bild geprüft, nicht am Gerät. Offen am Gerät: Trailer, echte Downloads, Bildschirmtastatur beim Folgen-Sprung, Serien mit nachgeladenen Folgen.)

## H8 Designs
- [x] Mehr fertige Designs. (T-497, B-710: acht komplette Looks und fünf Hintergründe; im Bild geprüft, nicht am Gerät.)

## H9 Leistung (aus dem Diagnoseprotokoll)
- [x] Während die Smart Collections laden (rund 9 Minuten), werden Top-Listen und Sammlungen etwa alle 13 Sekunden neu berechnet, je 2 bis 3 Sekunden Arbeit.

(H9: T-498, gebaut, mit Tests und auf dem Baurechner gemessen, nicht am Gerät.)

## H10 Release-Sperre für die Zugangsdaten
- [x] Ein Release darf nie ohne die Google-Zugangsdaten erscheinen: `release.yml` bricht vor dem Bau ab, wenn `GOOGLE_CLIENT_ID` oder `GOOGLE_CLIENT_SECRET` fehlt oder unbrauchbar ist.

(H10: T-499, B-730. Prüfschritt als Shell mit erfundenen Werten durchgespielt; in GitHub Actions nicht gelaufen.)

## H11 Fokus im Player
- [x] Play/Pause blieb in der Akzentfarbe gefüllt, während der Cursor auf einer anderen Taste stand. Jetzt gilt die Regel aus H2 auch für die runden Tasten im Film-, Serien- und Live-Player.

(H11: T-500, B-740, gebaut und im Bild geprüft. Nicht am Gerät.)

## H12 Kopfzeile (Nutzer, 23.12.)
- [x] Die Symbole oben rechts stehen wieder in einer runden Pille wie vor dem Redesign: halb durchsichtig mit feinem hellem Rand. Nur die Form ändert sich: Alle vier Knöpfe bleiben (Neu laden, Glocke, Profil, Schnelleinstellungen). Vom Nutzer entschiedene Ausnahme von "Kein Glas", nur für diese Pille.

(H12: T-501, B-750, gebaut und im Bild geprüft. Nicht am Gerät. Live TV, Kategorien, TV-Guide und Sports Hub haben nur einzelne Kopfzeilen-Knöpfe, nicht diese Leiste; dort unverändert.)

## H13 Handy als Tastatur (Nutzer, 23.12.)
- [x] Ist am TV ein Eingabefeld offen, kann man auf der Handyseite (QR-Code) mit der Tastatur des Handys hineinschreiben.

(H13: T-502, B-760, gebaut, mit Tests (echter lokaler Server) und im Bild geprüft. Nicht am Gerät; die Systemtastatur des TVs zusammen mit dem Handy ist ungeprüft.)

## H14 Texte (Nutzer, 23.12.)
- [x] API-Schlüssel wieder als lesbaren Text zeigen, nicht als Punkte.
- [x] Sports Hub > Teams: "(Handy-Tastatur funktioniert)" im Suchfeld entfernen.

(H14: T-503, B-770 und B-771. Gebaut und im Bild geprüft, nicht am Gerät.)

## H15 Sehr große Schrift
- [x] Kacheln und Senderzeilen werden bei "Sehr groß" abgeschnitten (Fund aus H8).

(H15: T-504, B-780, gebaut und im Bild geprüft: Startseite, Senderliste, TV-Guide, Senderliste im Player. Nicht am Gerät. Favoritenkarten, Sports-Hub-Kanäle und Schnellkacheln wachsen mit, ohne eigenes Bild.)

## H16 Kategorien (Nutzer, 23.12.)
- [x] Filme und Serien > Kategorien: Die Sortierung der Titel gilt heute erst, wenn man eine Kategorie öffnet. Sie soll auch die Poster rechts in der Listenansicht ordnen und dort wählbar sein.

(H16: T-507, B-787 und B-788, gebaut und im Bild geprüft, nicht am Gerät. Handy quer: Titel-Sortierung nur in den Schnelleinstellungen.)

