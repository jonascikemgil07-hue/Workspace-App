# Mitwirken

## Entwicklungsumgebung

- JDK 17
- Android SDK 35
- Android Studio oder Gradle Wrapper

```bash
./gradlew assembleDebug
```

## Pull Requests

1. Änderungen klein und fachlich klar halten.
2. Bestehende Architektur und Designsprache verwenden.
3. Keine API-Keys, Geräte-Dumps, Datenbanken oder persönlichen Inhalte committen.
4. Light und Dark Mode sowie relevante Tastatur- und Navigationsabläufe prüfen.
5. Vor dem Pull Request mindestens `assembleDebug` ausführen.
6. Funktionale Änderungen in README, Changelog oder passenden Docs dokumentieren.

## Stil

- Kotlin-Code folgt den bestehenden Compose- und Repository-Mustern.
- Room-Zugriffe gehören nicht auf den Main Thread.
- Lange Listen benötigen stabile Keys.
- Animationen müssen reduzierte Animationen respektieren.
- UI-Texte sind deutsch, ruhig und konkret.

## Fehler melden

Bitte beschreibe Android-Version, Gerät, App-Version, reproduzierbare Schritte sowie erwartetes und tatsächliches Verhalten. Keine privaten Notizen oder API-Keys anhängen.
