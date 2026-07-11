# Physical Device Quality Audit

Datum: 2026-06-22

## Geraet

- Geraet: Google Pixel 9 (`58020DLAQ003MY`)
- Android: 17 / SDK 37
- Aufloesung: 1080 x 2424 px
- Dichte: physisch 420 dpi, Override 437 dpi
- Schriftskalierung: 1.0
- Display-Inset laut Window-Dump: Status-/Cutout-Bereich ca. 173 px oben, Gestenleiste ca. 66 px unten

## Build und Installation

- Debug-Build: erfolgreich mit `assembleDebug`
- Finale APK: `outputs/workspace-debug-physical-qa.apk`
- Installation auf physischem Geraet: erfolgreich per ADB
- App-Start: erfolgreich, kein weisser Screen, kein Crash
- Logcat nach finalem Start/Test: keine `AndroidRuntime`, `FATAL EXCEPTION`, Room-, SQLite-, StrictMode- oder ANR-Treffer fuer die App

## Screenshots

- Dashboard Start: `outputs/physical-final-start.png`
- Dashboard Scroll/Fade: `outputs/physical-dashboard-scrolled.png`
- Editor: `outputs/physical-editor-tasklist.png`
- Editor Aktionssheet final: `outputs/physical-final-actions.png`
- Suche mit Tastatur: `outputs/physical-search.png`
- Datenbank Tabelle: `outputs/physical-database.png`
- Datenbank Board vor Korrektur: `outputs/physical-database-board.png`
- Datenbank Board final: `outputs/physical-final-board-312.png`
- KI Empty State: `outputs/physical-ai-empty.png`
- KI Keyboard final: `outputs/physical-final-ai-keyboard.png`

## Getestete Ablaeufe

### Vollstaendig getestet

- Physisches Geraet erkannt und als `device` verwendet.
- Debug-Build erstellt, installiert und gestartet.
- Dashboard geladen, bestehende lokale Daten sichtbar.
- Dashboard nach unten gescrollt; untere Schnellleiste und Fade visuell geprueft.
- Workspace-Seitenstruktur sichtbar geprueft; Einrueckung, lange Titel und Bottom-Overlay kontrolliert.
- Seite aus Workspace geoeffnet.
- Editor mit langem Titel geprueft.
- To-do-Bloecke, Trennlinie, Textblock und Editor-Toolbar sichtbar geprueft.
- Editor-Aktionssheet geoeffnet und nach UI-Korrektur erneut geprueft.
- Suche geoeffnet, Suchbegriff `Mathe` eingegeben, Ergebnisse aus Seitentiteln und Block-/Datenbankinhalten geprueft.
- Aufgaben-Datenbank geoeffnet.
- Tabellenansicht geprueft.
- Board-Ansicht geoeffnet, horizontal gescrollt und nach Korrektur erneut geprueft.
- KI-Ansicht ohne API-Key geoeffnet.
- KI-Eingabe fokussiert, Tastatur geoeffnet und nach Korrektur erneut geprueft.
- App nach Neuinstallation gestartet, bestehende Daten blieben sichtbar.

### Teilweise getestet

- Datenbankeintrag als Seite: Tabellen- und Boardeintraege waren sichtbar und klickbar, eine vollstaendige Bearbeitung aller Eigenschaften wurde in diesem Durchlauf nicht durchgespielt.
- Statuswechsel im Board: Status-Pills waren sichtbar; Drag-and-drop ist nicht implementiert, Statuswechsel per Pill wurde nicht vollstaendig durchgespielt, um bestehende Nutzerdaten nicht unnoetig zu veraendern.
- Templates: Template-Flow wurde in diesem Durchlauf nicht erneut durch Erzeugen einer weiteren Seite veraendert.
- Papierkorb und Wiederherstellen: UI war aus vorherigen Phasen vorhanden, wurde auf dem physischen Geraet in diesem Durchlauf nicht vollstaendig durch Loeschen/Wiederherstellen bestehender Daten getestet.
- API-Key-Bereich: Kein Key wurde ausgelesen, angezeigt oder protokolliert; der leere KI-Zustand wurde getestet.

### Noch offen

- Voller End-to-End-Test: neue Seite erstellen, umbenennen, duplizieren, verschieben, loeschen und aus Papierkorb wiederherstellen.
- Voller Template-End-to-End-Test mit anschliessender kontrollierter Bereinigung einer Testseite.
- Voller Datenbank-End-to-End-Test: Eintrag erstellen, Eigenschaften bearbeiten, App neustarten, Persistenz pruefen.
- KI mit echtem Gemini-Key und echter Antwort wurde bewusst nicht getestet, weil kein Key angezeigt oder aus Logs gelesen werden soll.
- Rotationstest ist eingeschraenkt, da die App aktuell auf Portrait ausgerichtet ist.

## Gefundene Probleme

1. Datenbank-Board war auf dem Pixel 9 zu breit/unguenstig positioniert.
   - Vorher wurden Spalten und Karten bei normalem horizontalem Swipe seitlich zu stark abgeschnitten.

2. KI-Empty-State kollidierte im Keyboard-Zustand visuell mit dem reduzierten Hoehenbereich.
   - Der Composer blieb zwar ueber der Tastatur, aber Icon und Beschreibung konnten nach oben gedrueckt und angeschnitten wirken.

3. Aktions-Bottom-Sheets wirkten auf dem realen Geraet noch etwas schwer.
   - Zeilen, Icons und Schrift waren funktional, aber optisch groesser als die restliche kompakte UI.

4. Tabellenansicht schnitt lange Namen frueh ab.
   - Die Name-Spalte war knapper als noetig.

## Umgesetzte Korrekturen

- `WorkspaceComponents.kt`
  - Aktionszeilen in Bottom-Sheets kompakter gemacht.
  - Icons von 20 dp auf 18 dp reduziert.
  - Vertikales Padding reduziert.
  - Schrift von `titleMedium` auf ruhigere `bodyLarge`-Stufe umgestellt.
  - Gruppenkartenradius leicht reduziert.

- `DatabaseRoute.kt`
  - Tabellen-Gesamtbreite vergroessert.
  - Name-Spalte von 230 dp auf 300 dp erweitert.
  - Status- und Prioritaetsspalten leicht kompakter gesetzt.
  - Board-Spaltenbreite von 292 dp auf 312 dp angepasst.
  - Board-Abstaende und Ecken leicht beruhigt.

- `AiRoute.kt`
  - Tastaturzustand ueber `WindowInsets.ime` erkannt.
  - KI-Empty-State bei sichtbarer Tastatur kompakt gemacht.
  - Icon und Setup-Button werden im Keyboard-Zustand ausgeblendet, damit keine Elemente angeschnitten oder ueberlagert werden.
  - Composer bleibt mit `imePadding` ueber der Tastatur.

## Performance und Stabilitaet

- Keine blockierenden Datenbank- oder Netzwerkfehler im Logcat gefunden.
- Dashboard-Scroll, Datenbank-Board-Scroll und Suche wirkten auf dem Pixel 9 fluessig.
- Lazy-Listen mit stabilen Keys waren in den geprueften Bereichen sichtbar im Einsatz.
- Keine teuren Blur-Effekte im Dashboard-Fade verwendet.
- Keine API-Keys oder sensiblen Inhalte wurden ausgegeben.

## Unterschiede Emulator vs. physisches Geraet

- Das physische Pixel 9 hat einen hohen oberen Cutout-/Statusbereich. Die bestehende Top-Inset-Behandlung funktionierte im Dashboard, Editor, Suche, Datenbank und KI grundsaetzlich korrekt.
- Das reale Keyboard reduziert die nutzbare Hoehe deutlich; dadurch wurde der KI-Empty-State-Fehler sichtbar, der im normalen Empty-State nicht auffiel.
- Die Board-Spalten wirkten auf dem realen Display anders als in statischen Screenshots: normales Swipen musste nach der Korrektur besser lesbare Spalten ergeben.

## Bekannte Einschraenkungen

- Board-Spalten sind jetzt nutzbar, aber noch nicht mit Snap-Verhalten versehen. Ein spaeterer Pager-/Snap-Fling waere hochwertiger.
- Datenbanktabellen sind mobil lesbar, aber eine dauerhaft sichtbare erste Spalte waere fuer groessere Datenmengen besser.
- Der KI-Test ohne API-Key ist stabil; echter Gemini-End-to-End-Test bleibt offen.
- Papierkorb, Backup/Import und Templates sollten mit bewusst angelegten Testdaten in einem separaten Durchlauf voll automatisiert getestet werden.
