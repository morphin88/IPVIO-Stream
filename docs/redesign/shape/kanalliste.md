# Shape: Kanalliste

Grundlage für `../gallery.html`, Schritt 2a. Annahmen sind markiert.

## Wer, wo, wozu

- **TV:** Jemand will umschalten, kennt den Sender oder nur die Art der Sendung.
- **Telefon:** Dieselbe Aufgabe mit dem Daumen, in einer sehr langen Liste.
- **Hauptaufgabe:** einen Sender finden und sehen, ob sich das Umschalten lohnt. Erst danach kommen Sortierung und Ansicht.
- **Erfolg:** Aktueller Sender, laufende Sendung und Ende sind auf einen Blick klar, auch aus 3 m.

## Inhalte nach Vorrang

1. Nummer, Logo, Name
2. Was läuft, seit wann, bis wann
3. Was kommt danach
4. Bild und Kurztext des gewählten Senders
5. Kategorien
6. Schnellmenü: Sortierung, Ansicht, Vorschau, Playlist, Alle Einstellungen

## Zustände und Spannweiten

- Bis über 20.000 Sender: nur sichtbare Zeilen zeichnen, schneller Sprung über Kategorie, Seite oder Nummer.
- Namen wie `DE | Beispielsender Regional HD (BACKUP)`: vollständig lesbar, spätestens beim ausgewählten Sender.
- Ohne Logo: Kürzel aus dem Namen. Ohne Programmdaten: klarer Hinweis, der Sender bleibt gleichwertig startbar.
- Leere Kategorie, Laden, Fehler folgen in Schritt 2b.

## TV, Telefon hoch, Telefon quer

- **TV:** eine Hauptspalte, daneben Vorschau. Fokus auf einem Sender ändert Bild und Text sofort, startet aber nichts. OK startet, Zurück führt zur Liste und auf denselben Sender.
- **Hoch:** nacheinander statt nebeneinander. Kategorien als waagrechte Zeile, darunter die Liste. Antippen wählt aus, ein sichtbarer Knopf „Ansehen" startet.
- **Quer:** zwei Bereiche. Die Auswahl steht auf einer Seite fest, die Liste scrollt auf der anderen. Navigation flach oder seitlich, Kameraseite frei.
- Drehen behält Sender, Listenstelle und offenes Schnellmenü.

## Grenzen

Kein Eingriff in Programmdaten, Sortierlogik oder Wiedergabe. Namen werden nicht verändert, nur gegliedert dargestellt (Kürzel und Zusätze kleiner).

## Annahmen

- Bei der Auswahl wird das Bild der Sendung gezeigt; ob dort echtes Livebild läuft, hängt wie heute an der Einstellung „Vorschau".
- Zwei Schritte am Telefon (wählen, dann ansehen) sind sicherer als sofortiges Umschalten. Das ist eine Einschätzung, keine Messung.
