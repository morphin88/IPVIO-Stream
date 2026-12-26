# Neuordnung der Appearance-Einstellungen (Paket 4, T-388)

Stand 22.12.2026. Gespeicherte Schlüssel, Standardwerte und Backup bleiben unverändert. Keine Einstellung fällt weg. Die Seitennummern 2, 3, 4 und 17 bleiben.

## Kritik am heutigen Stand (`impeccable critique`, aus Code und Bild)

Heuristiken (0 bis 4): Status 2, Sprache 2, Kontrolle 1, Einheitlichkeit 1, Fehler vermeiden 2, Wiedererkennen 1, Effizienz 1, Schlichtheit 1, Fehler beheben 1, Hilfe 2. **14 von 40.**

| Schwere | Befund |
|---|---|
| P0 | **Drei verschiedene Vorschauen** für dieselbe Aufgabe: Mini-Bild auf „Ansicht", festes Feld auf „Design", graue Balken auf „Startseite anpassen" und „Menü". Keine zeigt die echte Seite. |
| P0 | Die echte Live-Vorschau gibt es nur für „Ansicht", hinter einem Zusatzknopf, und ihre Leiste **verdeckt unten oder oben genau die Reihen**, die sich ändern. Reihen und Farben lassen sich dort nicht ändern. |
| P1 | **Einstellungen der Startseite liegen auf drei Seiten:** Banner und Startseiten-Art unter „Ansicht", Reihen unter „Startseite anpassen", Kartengröße unter „Ansicht > Karten". |
| P1 | Die Seitenleiste liegt auf zwei Seiten: Position und Texte unter „Ansicht", Reihenfolge unter „Menü". |
| P1 | „Spalten (Raster)" und „Zeilen (Raster)" **wirken nicht auf das Raster**. Sie steuern nur noch die grauen Platzhalter beim Laden. Die wirksame Einstellung „Titel pro Zeile" fehlt auf der Seite. |
| P1 | „Vorschau beim Markieren" wurde an der Startseite gezeigt, wirkt dort aber nie. Sie gilt nur für das Raster und die Kategorien. |
| P1 | Ist die Reihe „Kacheln" aus, zeigt die Startseite „Live TV gerade" an anderer Stelle als die Liste im Editor. |
| P1 | Nichts lässt sich rückgängig machen. Zurücksetzen steht ganz unten. „Startseite anpassen" setzt Banner und Startseiten-Art nicht mit zurück. |
| P2 | „Design" hat sieben Reiter, manche mit nur einer Zeile. Die Uhr steht unter „Bildschirm anpassen", ein Hinweis zu Animationen unter „Anzeigegröße". |
| P2 | Eigene Farben erscheinen erst, nachdem man die Kachel „Eigene Farben" gewählt hat, unter einer langen Liste. |
| P2 | Suche: „Schriftgröße der ganzen App" führt auf „Ansicht", steht aber unter „Design". |
| P2 | Auf dem Handy fehlt jede Vorschau. |

## Neue Bedienung

Jede der vier Kacheln öffnet sofort dasselbe Studio: rechts eine schmale Leiste, daneben die **echte App**, verkleinert und vollständig sichtbar. Es gibt keinen Zwischenschritt mehr und nichts wird verdeckt.

- Die Vorschau springt zu dem, was die markierte Zeile ändert, und rahmt die markierte Reihe ein. Darunter steht, was die Zeile bewirkt.
- **Werte:** Links und Rechts ändern den Wert sofort, OK öffnet die Liste. Auf dem Handy öffnet Tippen die Liste.
- **Farben und Stile:** Eine Ebene tiefer in der Leiste. Schon das Markieren zeigt die Farbe an der echten Seite, OK übernimmt sie. Auf schwachen Geräten wirkt erst OK.
- **Sortieren:** OK nimmt die Zeile auf, Hoch und Runter verschieben sie, OK oder Zurück legt sie ab. Rechts daneben liegt das Auge zum Ein- und Ausblenden. Auf dem Handy erscheinen beim Aufnehmen zwei Pfeile.
- **Zurück** geht genau eine Ebene: aufgenommene Zeile ablegen, Unterliste schließen, Studio schließen. Danach ist man dort, wo man herkam (Kachel der Übersicht oder die Seite mit den Schnelleinstellungen).
- **Rückgängig** und **Zurücksetzen** stehen immer oben in der Leiste. Rückgängig nimmt Schritt für Schritt zurück, auch ein Zurücksetzen.
- **Schwaches Gerät:** kein laufendes Banner, kein Trailer, keine Sendervorschau, keine Probefarben beim Markieren; die Seite ist ohnehin schon die schlichte Fassung.

## Wo jede Einstellung steht

| Einstellung (Schlüssel) | Heute | Neu | Warum |
|---|---|---|---|
| Startseite: Große Vorschau / Klassisch (`home_classic`) | Ansicht > Startseite | Startseite anpassen | gehört zur Startseite |
| Banner wechselt (`hero_sec`) | Ansicht > Startseite | Startseite anpassen | gehört zur Startseite |
| Kartengröße (`card_size`) | Ansicht > Karten | Startseite anpassen | dort sieht man sie zuerst; gilt weiter überall |
| Bilder bei Filmen und Serien (`card_art`) | Ansicht > Karten | Startseite anpassen | wie Kartengröße |
| Vorschau beim Markieren (`preview_style`) | Ansicht > Karten | Ansicht, Gruppe Listen | wirkt nur im Raster und in den Kategorien, nicht auf der Startseite |
| Reihen zeigen und ordnen (`ipvio_homelayout`, `home_tiles`) | Startseite anpassen | Startseite anpassen | bleibt |
| Standard-Ansicht Raster / Kino (`detail2`) | Ansicht > Karten | Ansicht | gilt für Listen |
| Titel pro Zeile, Raster und Kino (`per_row`, `kino_per_row`) | nur Live-Leiste und Filterzeile | Ansicht | wirksame Einstellung statt der wirkungslosen |
| Standardsortierung (`browse_sort`) | Ansicht > Raster | Ansicht | bleibt |
| Ansicht der Kategorien (`list`) | Ansicht > Kategorien | Ansicht | bleibt |
| Spalten und Zeilen (`grid_cols`, `grid_rows`) | Ansicht > Raster | entfernt mit T-430 | Platzhalter folgen dem Raster; Schlüssel bleiben gespeichert |
| Position des Menüs (`pos`) | Ansicht > Seitenleiste | Menü | alles zum Menü an einem Ort |
| Immer mit Text (`labels`) | Ansicht > Seitenleiste | Menü | wie Position |
| Reihenfolge und Einträge (`menu_order`, `menu_hidden`) | Menü | Menü | bleibt |
| Stil (`look_style`) | Design > Stil | Design und Farbe | bleibt |
| Fertige Designs, Farbthema (`look_accent`, `look_bg`) | Design > Farbthema | Design und Farbe, Gruppe Farben | zwei getrennte Listen statt einer langen |
| Eigene Farben (`look_custom`, `look_custom2`) | Design > Farbthema, versteckt | Design und Farbe, eigene Zeile | immer erreichbar |
| Hintergrund (`look_bg`) | Design > Hintergrund | Design und Farbe, Gruppe Farben | bleibt |
| Anzeigegröße (`look_scale`) | Design > Anzeigegröße | Design und Farbe, Gruppe Schrift und Größe | drei Größen zusammen |
| Schriftart, Schriftgröße (`font2`, `text_scale`) | Design > Schriftart | Design und Farbe, Gruppe Schrift und Größe | wie Anzeigegröße |
| Animationen (`look_motion`) | Design > Animationen | Design und Farbe, Gruppe Bildschirm | ein Reiter für eine Zeile entfällt |
| Uhr anzeigen (`show_clock`) | Design > Bildschirm anpassen | Design und Farbe, Gruppe Bildschirm | bleibt |
| Bildschirmrand einstellen (`fit_x`, `fit_y`) | Design > Bildschirm anpassen | Design und Farbe, Gruppe Bildschirm | bleibt, nur TV |

Zurücksetzen gilt je Seite für genau die Einstellungen, die dort stehen. „Alles zurücksetzen" bleibt wie bisher.

## Entscheidungen ohne Rückfrage

- „Klassisch" bleibt wählbar, weil der Nachtauftrag „keine Einstellung fällt weg" jünger ist als STOP 1.
- Die Leiste steht immer rechts wie die Schnelleinstellungen (bei Arabisch und Hebräisch links).
- Die Vorschau ist die echte App, kein Nachbau. Sie zeigt eigene Titel und reagiert auf jede Einstellung, auch auf künftige.
