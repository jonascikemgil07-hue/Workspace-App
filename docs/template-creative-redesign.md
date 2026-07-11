# Template Creative Redesign

Stand: 2026-07-02

Betrifft ausschließlich die drei Vorlagen **Schnelle Notiz**, **Wochenplanung** und **Aufgaben-Datenbank**.
Ziel dieser Iteration: nicht nur andere Inhalte, sondern **drei eigenständige kleine Werkzeuge** mit je
eigener visueller Logik, eigenem Arbeitsfluss und eigenem Interaktionsschwerpunkt. Keine kopierten
fremden Assets, Namen oder Layouts.

## Warum die Vorlagen vorher generisch wirkten

- Alle Vorlagen liefen durch **denselben flachen Block-Renderer**: eine Folge aus Überschriften,
  Absätzen, Bulletpoints und Checkboxen. Nur die Inhalte unterschieden sich.
- Eine vorherige Iteration hatte Akzentfarben ergänzt (Callout-Tönung, Abschnitts-Leisten). Das half,
  löste das Kernproblem aber nicht: **Struktur und Bedienung waren weiterhin identisch** – dieselbe Liste,
  nur eingefärbt. Besonders die Wochenplanung blieb eine lange Kette gleich großer Heading3-Abschnitte.
- Es gab keine vorlagenspezifische Oberfläche: eine schnelle Notiz, ein Wochenplaner und ein
  Aufgabenbereich fühlten sich beim Lesen und Bedienen gleich an.

## Enabler: eindeutige Vorlagen-Identität ohne DB-Migration

Die drei Vorlagen bekommen **eigene Icon-Keys** (`quicknote`, `weekplan`, `taskdb`) statt der geteilten
`note`/`calendar`/`tasks`. Der Editor erkennt daran präzise die Vorlage und wählt ein eigenes Layout –
ohne Kollision mit anderen Vorlagen (Meeting-Notiz, Habit-Tracker …) und **ohne Schema-Migration**
(`icon` ist bereits ein gespeichertes Seitenfeld). `templateLayoutFor(icon)` liefert `Note`, `Weekly`
oder `Default`; alle übrigen Seiten laufen unverändert über den bestehenden flachen Renderer.

Wichtig: Alle drei Layouts **umschließen ausschließlich die vorhandenen, editierbaren Block-Composables**
(`TextBlock`, `TodoBlock`, `ToggleBlock`, `CalloutBlock`, `BlockRow`). Es entsteht kein zweiter Datenpfad –
jede Zeile bleibt ein echter, lokal gespeicherter, suchbarer Block.

## Designidee pro Vorlage

### Schnelle Notiz — „Capture-Space" (Blau)

Interaktionsschwerpunkt: **sofort schreiben**.

- **Hero-Schreibbereich** (`NoteHeroCapture`): ein großer, beim Öffnen automatisch fokussierter
  Eingabebereich mit dem Prompt „Was möchtest du festhalten?". Er dominiert die Seite; der aktuelle
  Gedanke ist immer der wichtigste Inhalt.
- Darunter nur eine **ruhige, kompakte Struktur** (`NoteTailCard`) auf gedämpfter Fläche: ein
  „Nächster Schritt"-To-do und ein einklappbares „Später ansehen". Bewusst zurückhaltend.
- Header zeigt das **heutige Datum** (echte Uhr).
- Keine Überschriftenkette, keine riesigen Titel, kein Erklärtext.

### Wochenplanung — „Wochen-Arbeitsbereich" (Violett)

Interaktionsschwerpunkt: **die Woche schnell strukturieren**; jede Zone sieht anders aus und wird anders bedient.

- Header mit **echter Kalenderwoche + Datumsspanne** (`KW 27 · 30. Juni – 6. Juli`, aus `java.time`).
- Die flache Blockliste wird in **eigenständige Zonen-Karten** zerlegt (`parseWeeklyZones`): ein
  führender Callout wird zur **Fokus-Karte** (kräftigere Akzentfläche, „Nordstern" oben), jede
  Überschrift startet eine eigene Karte.
- Der Zonentyp bestimmt die Darstellung des Körpers (`WeeklyZoneRow`):
  - **Die wichtigsten drei** → Rang-Zeilen mit Akzent-Nummern-Badges.
  - **Termine & Deadlines** → Termin-Zeilen mit Akzentpunkt statt gewöhnlichem Bullet.
  - **Aufgaben nach Bereichen** → Checkbox-Zeilen.
  - **Rückblick** → einklappbarer Toggle.
- Robust gegenüber Nutzer-Edits: Umbenennen, Ergänzen, Löschen und neue Blöcke landen in der passenden
  Zone; Dividers sind nicht nötig (die Karten trennen selbst).

### Aufgaben-Datenbank — „Aufgaben-Arbeitsbereich" (Grün)

Interaktionsschwerpunkt: **schnell erfassen, Überblick behalten, zur Aufgabe springen** – mit echter
Datenbanklogik (`DatabasePanel`, gespeist aus `observeDatabasePanelForPage`).

- **Schnell-Erfassung** prominent oben: Textfeld + Enter/Häkchen → neue Aufgabe sofort.
- **Status-Filter-Chips mit echten Zählern** (`Alle N · Offen X · Erledigt Y`): schalten die Liste
  wirklich um (echte Interaktion, echte Daten – keine erfundenen Zahlen/Fortschritte).
- **Ansichts-Chips** Liste / Tabelle / Board öffnen die realen, unterschiedlichen Ansichten
  (`DatabaseRoute` mit `TableView`/`ListView`/`BoardView`).
- Kompakte Liste **offene Aufgaben zuerst**; „Alle N öffnen" für mehr.
- **Hochwertige, kontextabhängige Leerzustände** (nichts erfasst / nichts offen / nichts erledigt).

## Gemeinsame Designsprache

- Drei dezente, mitteltonige Akzente (Blau/Violett/Grün), immer nur mit niedriger Deckkraft über
  `Surface` → Light und Dark gleichermaßen ruhig, keine harten Farbflächen, keine starken Schatten.
- Gemeinsames Kopf-/Cover-Band (`TemplateHeader`): Icon-Kachel + Kategorie + funktionale Bildunterschrift.
- **Kein Dauer-Rauschen:** Die inline `…`-Blockaktionen erscheinen weiterhin nur beim fokussierten Block.

## Ersetzte / reduzierte generische Elemente

- Schnelle Notiz: Prompt-Callout + Divider + „Nächster Schritt"-Heading **entfernt** → durch den
  Hero-Schreibbereich ersetzt.
- Wochenplanung: die flache Kette aus fünf gleich großen Heading3 + Dividers **entfernt** → durch
  typ-spezifische Zonen-Karten ersetzt; Rang-Badges statt „1./2./3.", Termin-Punkte statt Bullets.
- Aufgaben-Datenbank: der bloße Einführungstext über einer generischen Liste **ersetzt** durch einen
  echten Arbeitskopf mit Filter-Zählern und offen-zuerst-Liste.

## Neue echte Interaktionen

- Auto-fokussierter Hero-Schreibbereich (Notiz).
- Status-Filter der Aufgabenliste über echte Zähler-Chips.
- Zonen-basierte Wochenstruktur, die editierte/ergänzte Blöcke korrekt einsortiert.

## Performance-Maßnahmen

- Zonen-Parsing (`parseWeeklyZones`) und `numberOrdinals` laufen als günstiger O(n)-Pass via
  `remember(state.blocks)`; keine Arbeit auf dem Main-Thread über die Komposition hinaus.
- Stabile `LazyColumn`-Keys/`contentType` je Zone/Hero/Tail; keine verschachtelten Scroll-Container
  (Zonen sind kleine, nicht scrollende Karten in der äußeren `LazyColumn`).
- Blocktext weiterhin über lokalen Textstate abgefedert; DB-Panel über `Dispatchers.Default`.
- Keine neuen Blur-/Canvas-Effekte oder schweren Animationen.

## Getestete Abläufe

<!-- wird nach dem Gerätetest ergänzt -->

## Bekannte Einschränkungen

<!-- wird nach dem Gerätetest ergänzt -->
