# Architektur

## Schichten

- `feature/*`: Compose-Routen und Feature-ViewModels
- `core/model`: Domänen- und UI-Modelle
- `core/designsystem`: Farben, Typografie, Icons und wiederverwendbare Komponenten
- `core/database`: Room-Entities, DAOs und Datenbankdefinition
- `data`: Workspace-, KI-, Backup- und Settings-Repositories
- `data/ai`: Gemini-Client und strukturierte Prompt-/Response-Verarbeitung

## Datenfluss

Compose beobachtet granulare `StateFlow`-Zustände aus ViewModels. ViewModels koordinieren Nutzeraktionen und rufen Repositories auf. Repositories kapseln Room, DataStore, Dateiexport und die optionale Gemini-API.

Die Template-Arbeitsbereiche verwenden normale Seiten- und Blockdaten. Eigene Compose-Layouts verändern nur Darstellung und Arbeitsfluss; Suche, Autosave, Duplizieren, Verschieben, Papierkorb und Backups bleiben mit denselben Daten verbunden.

## Persistenz

- Room: Workspace, Seiten, Blöcke, Datenbanken, KI-Chat und Vorschläge
- DataStore: nicht-sensitive Einstellungen
- Android Keystore: Schlüsselmaterial für den verschlüsselten Gemini-API-Key

## Performance-Grundsätze

- Keine Room-Abfragen auf dem Main Thread
- Stabile Keys in Lazy-Listen
- Debounced Touch-/Autosave-Aktualisierungen beim Tippen
- Kleine lokale Animationen statt Layoutanimationen kompletter Listen
- Reduzierte Animationen als zentraler Designsystem-Zustand
