# Installation

## APK von GitHub Releases

1. Öffne auf der GitHub-Seite **Releases**.
2. Öffne das neueste Release.
3. Lade `Workspace-<Version>.apk` herunter.
4. Öffne die Datei auf dem Android-Gerät.
5. Erlaube dem Browser oder Dateimanager bei Bedarf einmalig die Installation unbekannter Apps.
6. Bestätige die Installation.

Die Datei `SHA256SUMS.txt` im Release ermöglicht eine Integritätsprüfung der APK.

## Selbst bauen

Voraussetzungen: JDK 17 und Android SDK 35.

```bash
./gradlew assembleDebug
```

Windows:

```powershell
.\gradlew.bat assembleDebug
```

Ergebnis: `app/build/outputs/apk/debug/app-debug.apk`.

Installation per ADB:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Updates und Daten

Eine Installation mit derselben `applicationId` aktualisiert die bestehende App und behält lokale Daten normalerweise bei. Vor manuellen Experimenten empfiehlt sich dennoch ein JSON-Backup unter **Einstellungen > Sicherung**.
