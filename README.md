# Workspace for Android

Eine lokale, native Android-App für Notizen, Aufgaben, Projekte, Datenbanken, spezialisierte Templates und eine optionale Workspace-KI.

Workspace speichert Seiten und Einstellungen auf dem Gerät. Die App funktioniert vollständig offline; nur KI-Anfragen benötigen Internet und einen selbst hinterlegten Google-Gemini-API-Key.

## App herunterladen

Die aktuelle APK findest du auf der GitHub-Seite unter **Releases > Latest**. Öffne dort `Workspace-<Version>.apk` auf deinem Android-Gerät und bestätige bei Bedarf die Installation aus dieser Quelle.

Alternativ erzeugt jeder erfolgreiche GitHub-Actions-Build ein zeitlich begrenzt verfügbares APK-Artefakt. Details stehen in [docs/INSTALLATION.md](docs/INSTALLATION.md).

> Die Release-APK wird aktuell als Debug-Build erzeugt. Sie ist installierbar, aber noch nicht für den Google Play Store signiert.

## Eindrücke

| Template-Browser | Schnelle Notiz |
| --- | --- |
| ![Template-Detailansicht](docs/images/template-browser.png) | ![Editor der schnellen Notiz](docs/images/quick-note-editor.png) |

## Funktionen

- Lokale Seitenhierarchie mit Unterseiten, Favoriten, Recents, Papierkorb und Wiederherstellung
- Blockeditor für Text, Überschriften, Listen, Todos, Callouts, Zitate, Code, Bilder und Unterseiten
- Lokale Suche über Seitentitel, Blöcke und Datenbankwerte
- Aufgaben-, Projekt- und freie Datenbanken mit Liste, Tabelle und Board
- Kuratierter Template-Browser mit spezialisierten Arbeitsbereichen für Planung, Projekte, Lernen und Training
- Lokale JSON-Backups sowie Markdown-Export einzelner Seiten
- Light Mode, Dark Mode und reduzierte Animationen
- Optionale Workspace-KI mit lokaler Quellensuche, Quellenanzeige, Änderungsvorschau, Bestätigung und Undo
- Antwortmodi Schnell, Ausgewogen und Expert

## Voraussetzungen

- Android 8.0 / API 26 oder neuer
- Android Studio oder JDK 17 und Android SDK 35
- Für die optionale KI: eigener Gemini-API-Key

## Lokal bauen

```bash
git clone <repository-url>
cd workspace-android
./gradlew assembleDebug
```

Unter Windows:

```powershell
.\gradlew.bat assembleDebug
```

Das APK liegt danach unter `app/build/outputs/apk/debug/app-debug.apk`.

## KI und Datenschutz

Ohne API-Key bleibt die komplette App nutzbar. Der API-Key wird in privaten App-Preferences gespeichert und mit einem Schlüssel aus dem Android Keystore verschlüsselt. Er wird nicht in `BuildConfig`, Logs, Backups oder Git-Dateien geschrieben.

Bei einer KI-Anfrage durchsucht die App den Workspace lokal und sendet nur relevante Ausschnitte. Seiten können zusätzlich hervorgehoben werden. Schreibaktionen werden zuerst als Vorschlag angezeigt und müssen bestätigt werden.

Konfigurierte Modelle:

- Schnell: `gemini-3.1-flash-lite`
- Ausgewogen: `gemini-3-flash-preview`
- Expert: `gemini-2.5-pro`

Mehr dazu: [docs/PRIVACY.md](docs/PRIVACY.md) und [docs/workspace-ai-architecture.md](docs/workspace-ai-architecture.md).

## Architektur

- Kotlin und Jetpack Compose
- Single-Activity-App mit Navigation Compose
- MVVM/UDF mit Feature-ViewModels
- Room für Seiten, Blöcke, Datenbanken, Chatverlauf und Vorschläge
- DataStore für App-Einstellungen
- Repository-Schicht für Workspace, KI, Backup und Einstellungen
- Android Keystore für den Gemini-API-Key

Eine Paketübersicht steht in [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Releases

Ein Tag im Format `v*` startet den Release-Workflow:

```bash
git tag v1.0.0
git push origin v1.0.0
```

GitHub Actions baut das APK, erzeugt eine SHA-256-Prüfsumme und veröffentlicht beides in einem GitHub Release.

## Mitwirken

Fehlerberichte und klar abgegrenzte Pull Requests sind willkommen. Bitte zuerst [CONTRIBUTING.md](CONTRIBUTING.md) lesen. Sicherheitsprobleme gehören nicht in öffentliche Issues; Hinweise stehen in [SECURITY.md](SECURITY.md).

## Lizenz

Der Quellcode und die App sind derzeit nicht unter einer Open-Source-Lizenz freigegeben. Siehe [LICENSE](LICENSE).
