# Template Visual Foundation

Stand: 2026-07-01

Betrifft gezielt die drei Vorlagen **Schnelle Notiz**, **Wochenplanung** und **Aufgaben-Datenbank**.
Ziel: drei klar unterscheidbare, direkt nutzbare Arbeitsbereiche statt generischer Seiten mit
austauschbaren Überschriften. Keine kopierten fremden Assets, Texte oder Layouts.

## 1. Gemeinsames Template-Designsystem

Neu: `core/designsystem/TemplateVisual.kt`.

- `TemplateVisual(accent, icon, label)` + `templateVisualForIcon(icon)`.
- Die visuelle Identität wird aus dem vorhandenen Seiten-Icon abgeleitet – **keine Schema-Migration**,
  kein neues DB-Feld. Bestehende und neue Seiten bekommen denselben ruhigen Akzent.
- Drei bewusst verschiedene, mitteltonige Akzente:
  - Notiz → Blau `#4F7C9A`
  - Planung (Wochenplanung) → Violett `#8B6F9E`
  - Aufgaben (Aufgaben-Datenbank) → Grün `#6D7F45`
  - (zusätzlich Projekt → Amber, Datenbank → Blaugrau)
- Akzente werden nur mit niedriger Deckkraft über `WorkspaceColors.Surface` gelegt oder als Icon-Tint
  genutzt → in Light und Dark gleichermaßen ruhig, keine grellen Material-Flächen.

**Template-Header** (`TemplateHeader` in `EditorRoute.kt`): kompakte Akzent-Icon-Kachel + Kategorielabel
über dem Titel. Wird nur für erkannte Vorlagen-Icons gezeigt; neutrale Seiten (leere Seite, Dashboard)
bleiben schlicht.

**Reduziertes Block-Rauschen** (zentrale Editor-Änderung, wirkt auf alle Vorlagen und normale Seiten):

- Die inline `…`-Blockaktionen erscheinen **nur beim fokussierten Block** (`BlockMoreButton` nur bei
  `focused`). Im Lesezustand ist die Seite ruhig wie ein fertiger Arbeitsbereich.
- Absätze und Überschriften haben **keine dauerhaften Präfix-Glyphen** mehr (früher „T"/Notes-Icon links
  an jeder Zeile). Typ ändern weiterhin über Block-Aktionen und Slash-Menü erreichbar.
- Divider/Bild werden durch Antippen fokussierbar, damit ihre Aktion ohne Dauer-Icon erreichbar bleibt.

## 2. Die drei Vorlagen im Detail

### Schnelle Notiz (Capture-first)

`WorkspaceRepository.productiveTemplateSpecs(Note)`:

- Callout „Was möchtest du festhalten?" (visuell abgesetzter Prompt)
- leerer Absatz = eigentlicher Schreibbereich, **beim Öffnen automatisch fokussiert**
  (`FocusRequester`, nur für Note-Seiten, genau einmal pro Öffnen)
- Divider
- Heading3 „Nächster Schritt" + leeres To-do (kleine konkrete Aktion)
- Toggle „Später ansehen" (zurückhaltend, einklappbar)

Deutlich leichter und kürzer als die anderen zwei Vorlagen; lädt direkt zum Schreiben ein.

### Wochenplanung (gegliederte Wochenfläche)

`WorkspaceRepository.productiveTemplateSpecs(Weekly)`:

- Callout „Wochenfokus: …" (hervorgehobene Fläche)
- Heading3 „Die wichtigsten drei" + 3 nummerierte Punkte
- Divider · Heading3 „Termine & Deadlines" + Bullets
- Divider · Heading3 „Aufgaben nach Bereichen" + To-dos (Schule/Arbeit, Projekt, Alltag –
  **keine starre Montag–Sonntag-Kopie**)
- Divider · Heading3 „Nicht vergessen" + Bullet
- Divider · Heading3 „Rückblick" + Toggle

Gruppierung über kleine Heading3-Titel + Dividers statt vieler gleich großer H1/H2. Jeder Bereich hat
einen klaren Zweck (Fokus / Prioritäten / Termine / Aufgaben / Reflexion).

### Aufgaben-Datenbank (funktionaler Aufgabenbereich)

Blockseite: nur ein kurzer, nicht dominanter Einführungs-Callout.
Darunter rendert der Editor ein **echtes, funktionsfähiges Aufgaben-Panel** aus der verknüpften
Datenbank (`DatabasePanel` in `EditorRoute.kt`, gespeist über `observeDatabasePanelForPage`):

- Kopf mit Datenbankname + Live-Anzahl.
- **Schnell-Erfassung**: Textfeld + Enter/Häkchen → neue Aufgabe sofort, Feld bleibt für die nächste offen.
- **Ansichts-Chips** Liste / Tabelle / Board → öffnen die vorhandene `DatabaseRoute` mit der jeweils
  passenden Startansicht (neuer optionaler Nav-Parameter `view`).
- Kompakte Item-Liste (max. 6) mit Checkbox, Titel (öffnet die Aufgabe) und Status-Pille (Klick = Status
  weiterschalten); „Alle N Aufgaben öffnen" für mehr.
- Ehrlicher Leerzustand statt Fake-Statistik.

Keine Attrappe: es werden ausschließlich die realen Werte/Funktionen der bestehenden Datenbanklogik genutzt.

## 3. Behobene Probleme (QA-Pass, echter Gerätetest auf Pixel 10 Pro)

Visuelle Fehler:

- **Nummerierte Listen zählten falsch** („3. 4. 5." statt „1. 2. 3."), weil die globale Blockposition
  statt der Position im Listenlauf verwendet wurde. Fix: `numberOrdinals` zählt innerhalb des
  zusammenhängenden `NumberedList`-Laufs (render-time, wirkt auch auf bestehende Seiten).
- Dauerhafte `…`-Menüs an jedem Block entfernt (nur noch bei Fokus).
- Dauerhafte Typ-Präfix-Glyphen an Absätzen/Überschriften entfernt.

Logik / Datenfluss:

- Aufgaben-Datenbank öffnete früher als reine Doku-Seite; jetzt echtes Panel mit Zugriff auf Liste/
  Tabelle/Board und Schnell-Erfassung.
- Panel-Item → Aufgabenseite mit korrekter Breadcrumb („Privat / Aufgaben-Datenbank") und funktionierender
  Status-/Prioritäts-/Datumsbearbeitung.

## 4. Getestete Abläufe (real, nicht simuliert)

- Schnelle Notiz: Vorlage verwenden → Auto-Fokus + Tastatur offen → schreiben → Text bleibt nach Schließen
  erhalten; Light + Dark.
- Wochenplanung: rendern, Sektionen, korrekte Nummerierung 1/2/3; Light + Dark.
- Aufgaben-Datenbank: Vorlage verwenden → Leerzustand → Schnell-Erfassung (Anzahl 0→1, Feld geleert) →
  Item erscheint → Aufgabe öffnen (Eigenschaften Status/Priorität/Datum) → zurück → Board-Chip öffnet
  Board-Ansicht mit vorausgewählter Ansicht; Light + Dark.
- Integration: neue Seiten erscheinen in „Zuletzt verwendet"; Aufgabe erscheint in Dashboard „Heute";
  Daten bleiben nach mehrfachem Force-Stop/Neustart erhalten.

Build- und Teststatus: `:app:assembleDebug` erfolgreich; Debug-APK auf Pixel 10 Pro installiert und geprüft.

## 5. Performance

- `DatabasePanel` ist ein einzelnes LazyColumn-Item mit begrenzter Liste (`take(6)`), keine verschachtelten
  Scroll-Container.
- `observeDatabasePanelForPage` läuft auf `Dispatchers.Default` (kein Main-Thread-DB-Zugriff).
- Editor-VM nutzt zwei getypte `combine`-Ebenen (4 + 3 Flows), stabile LazyColumn-Keys/`contentType`
  bleiben erhalten.
- `numberOrdinals` ist ein günstiger O(n)-Pass via `remember(state.blocks)`.
- Auto-Fokus läuft genau einmal pro Öffnen; keine Fokus-Schleifen. Keine neuen schweren Animationen.

## 6. Bekannte Einschränkungen

- Bei geöffneter Tastatur kann die einklappbare „Tools"-Pille (Editor-Toolbar) das letzte Panel-Item
  leicht überlappen – bestehendes Editor-Verhalten, kein Datenproblem.
- Toggle-Blöcke („Später ansehen", „Rückblick") sind noch einfache einklappbare Zeilen ohne echte
  Unterblöcke (bestehende Editor-Grenze).
- Die Wochenplanung nutzt fünf gleich gestylte Heading3-Sektionstitel; bewusst beibehalten, da Dividers +
  Akzent-Callout die Gliederung tragen und mehr Sonderstile die Ruhe stören würden.
- Generelles Editor-Verhalten: jede Tasteneingabe schreibt sofort in die DB und löst ein Re-Observe der
  Blockliste aus (vorbestehend; durch lokalen Textstate abgefedert, hier nicht umgebaut).
