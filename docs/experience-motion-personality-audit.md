# Experience-, Motion-, Personality- und Visual-Polish-Audit

Stand: 2026-07-10

## Designrichtung

Die gewählte Richtung heißt **Ruhige Werkbank**. Der Workspace bleibt hell, warm und sachlich,
wirkt aber weniger technisch: ruhige Papierflächen, präzise Typografie, sparsame Akzentfarben und
kurze menschliche Texte. Zusätzliche Gestaltung wurde nur eingesetzt, wenn sie Orientierung,
Rückmeldung oder einen sinnvollen nächsten Schritt vermittelt.

Light und Dark Mode verwenden weiterhin dieselbe visuelle Hierarchie. Harte Material-Standardfarben
wurden bei Switches, Statusflächen und Interaktionszuständen durch die Workspace-Palette ersetzt.

## Motion-System

- Zentraler Rhythmus in `WorkspaceMotion`: 120 ms für direktes Feedback, 200 ms für normale
  Übergänge und 280 ms für einen bewussten Auftritt.
- Gemeinsames Easing ohne Bounce. Das frühere federnde Press-Feedback wurde durch eine sehr kleine,
  kontrollierte Skalierung ersetzt.
- Screenwechsel nutzen nur Alpha und eine kurze horizontale Translation. Pop-Navigation bewegt sich
  in die erwartete Gegenrichtung.
- Leere bzw. neu erschienene Zustände verwenden einmalig Alpha plus eine kleine Translation.
- Template-Details und Template-Aktionen erhalten dasselbe Press-/Entrance-Verhalten.
- Das Auf- und Zuklappen von `Privat` wird nur am Chevron sichtbar animiert; die lange Seitenliste
  selbst wird nicht layoutanimiert.
- Der Profil-Blinzler läuft deutlich seltener und wird bei reduzierter Bewegung vollständig statisch.
- `Reduzierte Animationen` schaltet Navigation, Entrance, Press-Scale, Dashboard-Auftritt,
  Checkbox-Crossfades, Profilbewegung und KI-Thinking soweit fachlich möglich ab bzw. auf `snap`.

## Neue Interaktionen und Rückmeldungen

- Dashboard-Aufgaben geben relevantes haptisches Feedback, verschwinden nach Abschluss konsistent
  aus `Heute` und bieten per Snackbar `Rückgängig` an.
- Datenbank-Checkboxen, Statuswechsel, Ansichtswechsel, Blockaktionen, Template-Erstellung,
  KI-Senden und wichtige Wiederherstellungsaktionen verwenden zurückhaltende Haptik.
- Seiten werden aus Home und Editor erst nach einer verständlichen Bestätigung in den Papierkorb
  gelegt.
- Endgültiges Löschen aus dem Papierkorb und Löschen eines KI-Chats verlangen eine separate,
  eindeutige Bestätigung.
- Der Aktivitäts-Screen erzeugt über seine sichtbare `Neue Seite`-Aktion nun wirklich eine Seite,
  statt nur zum Dashboard zurückzuspringen.
- Neue Datenbankeinträge heißen je nach Datenbanktyp `Neue Aufgabe`, `Neues Projekt`,
  `Neue Gewohnheit` oder `Neuer Eintrag`.
- Editor-Touchziele für Topbar, fokussierte Blockaktionen, Wochenbereiche und Schnellerfassung wurden
  vergrößert, ohne die langen Blocklisten zu animieren.

## Überarbeitete Texte und persönliche Momente

- Dashboard: ruhigerer Begrüßungspool, kompakter positiver Zustand für einen freien Tag und ein
  hilfreicher Hinweis bei noch fehlenden Recents.
- Suche: `Zuletzt geöffnet` statt des ungenauen Labels `Heute`; hilfreicher Leerzustand mit
  Suchbegriff, neuer nächster Aktion und eigener Löschaktion im Suchfeld.
- Aktivität: `Hier ist es ruhig` statt einer technisch wirkenden leeren Benachrichtigungsansicht.
- Editor: `Diese Seite wartet auf deine Ideen`, klare Exporttexte und markenunabhängiger
  KI-Vorschau-Status.
- KI: wärmerer Gesprächseinstieg, klarere lokale Speicherung, Seiten statt Dokumente als Kontext und
  verständlichere Offline-, Limit-, Verbindungs- und API-Key-Fehler.
- Einstellungen: `Bereit`/`Optional` statt `Aktiv`/`Leer`, sichere lokale Speicherung als
  Information statt eines wirkungslosen Schalters sowie persönliche Backup-/Papierkorb-Rückmeldungen.

## Editor-Erlebnis

- Der bisher irreführende Chevron im nicht klickbaren Breadcrumb wurde durch einen echten
  Speicherstatus ersetzt.
- Repository-Schreibvorgänge setzen `isSaving`; schnelle abgeschlossene Schreibvorgänge werden für
  360 ms zusammengefasst. Der Editor verzögert die Eingabe dabei nicht und zeigt anschließend den
  lokalen Speicherstatus.
- Seitenlöschung hat eine eigene Bestätigung. Block- und Aufgabenaktionen geben bei relevanten
  Zustandswechseln kurze Haptik.
- Die leere Seite bietet einen klaren ersten Absatz als nächsten Schritt, ohne technische Anleitung.

## Visuelle Verfeinerungen

- Wiederverwendbare `WorkspaceEmptyState`- und `WorkspaceStatusBanner`-Komponenten sorgen in Suche,
  Aktivität, Editor, Datenbanken und Einstellungen für dieselbe Hierarchie.
- Settings-Sektionsüberschriften sind kompakter und erhalten nur einen schmalen warmen Marker.
- Switches nutzen Workspace-Farben in Light und Dark Mode.
- Das Profil sitzt im Dark Mode auf der normalen Workspace-Fläche statt auf hartem Weiß.
- Status- und Leerzustände verwenden niedrige Akzentdeckkraft, feine Konturen und keine Schatten,
  Blur- oder Glasflächen.

## Usability-Korrekturen

- Aufgabenabschluss kann direkt rückgängig gemacht werden.
- Destruktive Seiten-, Papierkorb- und Chataktionen sind nicht mehr versehentlich sofort endgültig.
- Der feste Offline-Schalter, der optisch bedienbar war, funktional aber nichts ändern konnte, wurde
  durch eine ehrliche lokale Speicherinformation ersetzt.
- Die Suche lässt sich im Feld und im Leerzustand zurücksetzen.
- Der Editor zeigt Speichern statt eines scheinbar navigierbaren Breadcrumb-Chevrons.
- Kontextbegriffe wurden zwischen Workspace-Seiten, Suche und KI vereinheitlicht.
- Mehrere kompakte Touchziele wurden von 32-38 dp auf 40-48 dp vergrößert.

## Performance-Maßnahmen

- Nur Alpha, Translation und kleine Scale-Werte werden neu animiert; keine Blur- oder großen
  Canvas-Effekte wurden ergänzt.
- Keine komplette `LazyColumn`/`LazyRow` wird bei Änderungen animiert.
- Bestehende stabile Keys und `contentType`-Angaben bleiben erhalten.
- Der Editor-Speicherstatus debounced nur die Anzeige, nicht die Eingabe oder Persistenz.
- Navigation respektiert reduzierte Bewegung und verwendet kurze endliche Transitionen.
- Es wurden keine Datenmodelle, Room-Schemata oder synchronen Main-Thread-Zugriffe ergänzt.

## Geprüfte Abläufe

- Vorherzustand auf einem Pixel 10 Pro: Dashboard, KI-Chat und Einstellungen wurden gestartet,
  bedient und als Screenshots unter `outputs/experience-audit/` erfasst.
- Statische Prüfung aller Hauptbereiche: Home, Editor, Suche, Datenbanken, Templates, KI,
  Aktivität, Einstellungen, Theme und Motion-Helfer.
- `:app:compileDebugKotlin`: erfolgreich.
- `:app:lintDebug :app:assembleDebug`: erfolgreich, 0 Fehler.
- Finales APK: `app/build/outputs/apk/debug/app-debug.apk`.
- Lint meldet 58 bereits bestehende Hinweise zu veralteten Dependency-Versionen, Target API 35,
  fester Portrait-Ausrichtung und Launcher-Icon-Ressourcen; keine neue Quellcode-Warnung aus diesem
  Pass.

## Bekannte Einschränkungen

- Die drahtlose Verbindung zum physischen Pixel brach nach dem Vorher-Audit ab. Der finale APK-Stand
  konnte deshalb nicht erneut auf diesem Gerät installiert und visuell abgenommen werden.
- Der vorhandene `Pixel_9`-AVD blieb trotz Cold Boot und Wipe `offline`; der Emulator meldete unter
  anderem, dass er keine ADB-Protokollversion ermitteln konnte. Das ist eine lokale
  Emulator/Platform-Tools-Einschränkung, kein nachgewiesener App-Crash.
- Light/Dark und `Reduzierte Animationen` sind im Code vollständig verdrahtet und kompiliert, der
  finale visuelle Gerätevergleich muss nach Wiederherstellung von ADB wiederholt werden.
- Material-3-Bottom-Sheets behalten einen Teil ihrer frameworkeigenen Ein-/Ausblendbewegung.
- Textblöcke werden weiterhin direkt in Room gespeichert. Lokaler Textstate und stabile Keys halten
  die Eingabe direkt; ein späterer, sorgfältig flushender Persistenz-Debounce bleibt möglich.
- Ein vollständiger TalkBack-/Switch-Access-Test sowie automatisierte Compose-UI- und
  Macrobenchmark-Tests stehen noch aus.
