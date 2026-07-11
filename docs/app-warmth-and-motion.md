# App-Waerme, Farbe & Bewegung

Stand: 2026-07-01

Ziel: Die App freundlicher, persoenlicher und liebevoller im Detail wirken lassen — mehr Farbe wie
im Vorlagen-Reiter, ruhige Mikroanimationen, kleine Aufmerksamkeiten. Der ruhige, warme Grundstil,
Dark Mode und Performance bleiben erhalten. Keine grellen Flaechen, keine unruhigen Effekte.

## Zentrale Bausteine (neu)

- `core/designsystem/TemplateVisual.kt`
  - `WorkspaceAccent`: gemeinsame, mitteltonige Akzentpalette (Blau, Violett, Gruen, Amber, Slate,
    Terracotta, Teal, Rose). Dieselben Toene wie im Vorlagen-Browser.
  - `accentForIcon(icon)`: warmer Akzent fuer jedes Seiten-Icon. Wird ueberall genutzt, wo bisher
    nur Grau war.
- `core/designsystem/WorkspaceMotion.kt`
  - `LocalReduceMotion`: app-weite Bewegungspraeferenz, an der Wurzel aus den Einstellungen gesetzt
    (`MainActivity`). Jede Animation respektiert sie.
  - `Modifier.pressScale(interactionSource)`: ruhiges "gedrueckt"-Feedback (Flaeche schrumpft minimal,
    federt sanft zurueck).

## Farbe im Home

- **Datumzeile** ueber der Begruessung: "Mittwoch · Nachmittag · 1. Juli" in warmem Amber — informativ
  und persoenlich (`dashboardDateLine`, `daypartLabel`).
- **Kuerzlich-verwendet-Karten**: farbiges Kopfband + Icon-Kachel im Seitenakzent (statt grauem Band).
- **Datenbank-Chips**: Icon in Akzentkachel je Typ (Aufgaben gruen, Projekte amber, Trainingslog violett).
- **Dashboard-Listen** (Heute/Aktive Projekte): fuehrendes Icon in dezenter Akzentkachel.
- **Seitenbaum (Privat)**: Seiten-Icons im jeweiligen Akzent; Text/Chevron bleiben ruhig.
- **"Frag die KI"**: Sparkle in Violett als freundliche KI-Identitaet.

## Bewegung (ruhig, reduceMotion-fest)

- **Dashboard-Auftritt**: sanftes Einblenden + leichtes Aufsteigen beim ersten Anzeigen.
- **pressScale** auf Kuerzlich-Karten und Datenbank-Chips.
- **Animierte Checkbox** (`AnimatedCheckIcon`): weicher Crossfade leer <-> erledigt in Editor-To-dos und
  im Aufgaben-Panel.
- **Maskottchen-Blinzeln**: das Profilgesicht oben links blinzelt gelegentlich (Canvas-Augenhoehe).
- Alle Animationen schalten bei aktivem `reduceMotion` sauber ab (kein Ruckeln, kein Dauerlauf).

## Getestet (real, Pixel 10 Pro)

- Home Light + Dark: Datumzeile, farbige Chips, Karten, Seitenbaum-Icons, KI-Sparkle sichtbar und
  kontraststark in beiden Modi.
- `:app:assembleDebug` erfolgreich; APK installiert und geprueft.

## Bewusste Grenzen

- Akzente werden nur mit niedriger Deckkraft ueber Flaechen gelegt bzw. als Tint genutzt — keine
  vollflaechig bunten Kacheln, kein Scrapbook-Look.
- Chevrons, `...`-Menues und sekundaere Steuerungen bleiben neutral, damit die Farbe die Inhalte
  fuehrt und nicht die Bedienelemente.
- Keine neuen Dauer-Animationen ausser dem sehr seltenen, kurzen Blinzeln.
