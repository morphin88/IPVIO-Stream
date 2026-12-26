# Zweiter Arbeitsstrang: F13, F12, F11, F10

Damit es schneller geht, kann eine zweite Person diese vier Aufgaben aus `FEEDBACK-1.md` bauen, während F6 bis F9 auf `redesign` weiterlaufen. F14 (Gesamtprüfung) kommt erst, wenn beide Stränge zusammengeführt sind.

## Regeln

- **Eigener Branch `redesign-b`**, abgezweigt von `redesign`. Nie direkt nach `redesign`, `dev` oder `main` pushen. Zusammengeführt wird von der Haupt-Session.
- **Reihenfolge F13, F12, F11, F10.** Je Aufgabe eine neue Session, nie zwei gleichzeitig. Modell: Sonnet, Aufwand mittel, nie Opus.
- **Nummern:** Aufgabendateien ab **T-420**, Register ab **B-520**. Der andere Strang bleibt darunter.
- **Nicht anfassen:** Sports Hub, Discover, Serien- und Filmdetail, Startseite, Live-TV-Liste. Braucht ein gemeinsamer Baustein (`KeyLook.kt`, `Ui.kt`, `QuickPanel.kt`, `AppearanceStudio.kt`) eine Änderung, dann klein halten und nichts umbenennen.
- **Übersetzungen** in eine eigene neue Datei je Aufgabe (`DictT420.kt` usw.), nicht in vorhandene. CHANGELOG-Einträge kurz und ans Ende des Abschnitts `Unreleased`.
- Vor jeder neuen Aufgabe `origin/redesign` in `redesign-b` mergen, kein Rebase, kein Force-Push.
- Das Repo ist öffentlich: keine echten Playlists, Zugangsdaten oder Schlüssel in Code, Beispielen oder Bildern.

## Start

1. Schreibrecht auf dem Repo, in Claude Code eine neue Cloud-Session auf dem Branch `redesign` öffnen, Modell Sonnet, Aufwand mittel.
2. Den Prompt unten einfügen und `F13` durch die jeweilige Aufgabe ersetzen.
3. Nach dem Schlussbericht die nächste Session öffnen. Nach jeder fertigen Aufgabe dem Maintainer Bescheid geben.

```text
Du arbeitest allein an Aufgabe F13 aus docs/redesign/FEEDBACK-1.md (IPVIO Stream). Die Punkte sind vom Maintainer bestellt und freigegeben. Die Session muss ohne Rückfragen fertig werden.
Hole origin/redesign und origin/dev. Gibt es origin/redesign-b, dann checke ihn aus und merge origin/redesign hinein, sonst lege redesign-b von origin/redesign an.
Lies CLAUDE.md, docs/redesign/PARALLEL.md (gilt zuerst, auch für Branch und Nummern) und docs/redesign/FEEDBACK-1.md ganz. Halte dich an "Ablauf je Aufgabe", aber pushe nur nach redesign-b und schreibe den Schlussbericht hier in den Chat und kurz in die Aufgabendatei statt ihn zu senden.
Beachte die Hinweise zu dieser Aufgabe in docs/redesign/PARALLEL.md. Kein PR, kein Merge nach redesign, dev oder main, kein Force-Push, keine weitere Session.
```

## Hinweise je Aufgabe

### F13 Player für Live TV
- Knöpfe rund wie im DEV-Stand, schwarz mit feinem Rand (Rolle „title" aus `KeyRole`), **links** ausgerichtet, Fokus nach der Fokus-Einstellung (Standard Weiß), Name darunter beim Markieren. Runde Knöpfe als gemeinsamer Baustein, F12 benutzt ihn auch.
- Oben links Logo, Nummer, Sendername, darunter Uhrzeit, Sendung, Fortschritt und „Danach". LIVE oben rechts. Unten nur „Zuletzt gesehen", Knöpfe und Hinweistext. Der dunkle Verlauf nur so groß wie nötig, die Schrift bleibt über hellen Bildern lesbar.
- Eigene Einstellungsliste für Live TV: nur Sinnvolles. Untertitel nur, wenn der Sender welche hat. Score-Overlay ab Werk ausgeblendet, in den Einstellungen einschaltbar.
- Knöpfe wählen und ordnen, getrennt vom Filmplayer (`PlayerButtonPrefs.kt`). Neuer gespeicherter Schlüssel, vorhandene Wahl für Filme bleibt. Backup, Zurücksetzen und Einstellungssuche ergänzen.
- Umschalten, Senderliste, Zeitversatz, Aufnahme, Mehrfachansicht und Zurück bleiben, wie sie sind. An der Wiedergabe selbst nichts ändern.

### F12 Player für Filme und Serien
- Runde schwarze Knöpfe aus F13, **zentriert**. Alle Einstellungen wieder auf einer Ebene, ohne „Weitere Einstellungen". Laden: nur der drehende Kreis (`LoadingCircle`).
- Spulen, Intro überspringen, nächste Folge und Zusatzbild bleiben unverändert.

### F11 Appearance
- Das Studio gefällt dem Nutzer sehr: Muster behalten. In „Ansicht" die Gruppe „Beim Laden" samt „Spalten" und „Zeilen" entfernen; gespeicherte Werte dürfen nicht zu Fehlern führen, auch nicht aus alten Backups.
- Mehr und klar verschiedene Stile (Form der Karten und Knöpfe, Dichte, Kopfbereich, Menü, Hintergrund), jeder in der Vorschau auf den ersten Blick zu unterscheiden, dazu „Schwaches Gerät". Die automatische schlichte Fassung auf schwachen Geräten bleibt. Eine vorhandene Wahl bleibt gültig.
- Anzeigegröße, Schriftgröße, Schriftart und ähnliche Werte: Markieren zeigt sofort in der Vorschau, OK übernimmt, Zurück verwirft.

### F10 Einstellungen
- Suchfeld so hoch wie ein normaler Knopf. Kacheln der Übersicht: Beschreibungen ganz lesbar und gleich ausgerichtet, in allen Sprachen. Unterseiten deutlich dichter, vor allem API-Schlüssel.
- Bedienung vom Handy und große Schrift müssen weiter funktionieren.
