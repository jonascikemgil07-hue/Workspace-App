# Performance- und Animation-Audit

Datum: 23.06.2026

## Gerät und Build

- Primäres Testgerät: Pixel 9, ADB-Gerät `58020DLAQ003MY`
- Build-Typ: Debug APK
- Build-Ergebnis: `:app:assembleDebug` erfolgreich
- Installation auf Gerät: erfolgreich per Update-Installation, ohne App-Daten zu löschen

## Getestete Abläufe

- Kaltstart der App
- Dashboard-Scroll nach unten und zurück
- Wechsel zum KI-Reiter
- Zurück-Navigation aus der KI-Ansicht
- Suche öffnen und Eingabe über Tastatur
- Logcat-Kurzprüfung auf Crash-, Room-, SQLite- und StrictMode-Hinweise

## Gemessene Werte

Die Messwerte stammen aus `adb shell am start -W` und `adb shell dumpsys gfxinfo com.example.workspace`.

- Kaltstart vor Repository-Optimierung: `TotalTime 1179 ms`
- Kaltstart nach finalem Build: `TotalTime 1149 ms`
- Gemischte Aktionsrunde nach finalem Build:
  - Total frames rendered: `529`
  - Janky frames: `34 (6.43%)`
  - 50th percentile: `7 ms`
  - 90th percentile: `13 ms`
  - 95th percentile: `44 ms`
  - GPU 95th percentile: `3 ms`

Interpretation: GPU-Zeiten sind unauffällig. Die verbleibenden Spitzen liegen primär auf UI-/Layout-Seite, besonders bei Navigation plus Suche/Keyboard.

## Gefundene Performance-Probleme

- Mehrere Lazy-Listen hatten stabile Keys, aber keine `contentType`-Angaben. Das erschwert Compose das Wiederverwenden ähnlicher Listenelemente.
- Das animierte Profilgesicht lief dauerhaft, unabhängig von der Einstellung für reduzierte Animationen.
- Größere Repository-Flows mappten Entities zu UI-Modellen ohne explizites Auslagern der Mapping-Arbeit vom UI-Thread.
- Der Dashboard/Home-Screen nutzt weiterhin einen normalen Scroll-Container für die gesamte Seite. Bei sehr großen Seitenstrukturen ist ein vollständiger Lazy-Umbau sinnvoll.

## Umgesetzte Optimierungen

- `contentType` ergänzt für:
  - Editor-Blöcke
  - Suche: zuletzt verwendete Seiten und Ergebnisse
  - Datenbanken: Tabelle, Liste, Board-Spalten und Board-Karten
  - KI: Nachrichten, Chatliste und Kontext-Dokumentliste
  - Home: zuletzt verwendete Seiten und Templates
- Profilanimation respektiert jetzt `reduceMotion`. Bei reduzierten Animationen läuft keine permanente Infinite-Animation mehr.
- Ausgewählte KI-Kontextseiten werden per `remember` aus einer Map berechnet, statt bei jeder Composition mehrfach linear gesucht zu werden.
- Lange KI-Kontextchips werden begrenzt, damit horizontale Kontextleisten stabil bleiben.
- Repository-Mapping für größere Flows wird via `flowOn(Dispatchers.Default)` vom UI-Thread entkoppelt:
  - Seiten
  - Blöcke
  - Suche
  - Datenbanken
  - Datenbankeinträge
  - Dashboard-Aufgaben und Projekte

## Animationen

- Keine neuen dekorativen Animationen ergänzt.
- Die dauerhaft laufende Profilanimation wurde an die bestehende Bewegungsreduktion gekoppelt.
- Bottom-Sheets und Navigation wurden nicht grundsätzlich umgebaut, um bestehende Stabilität und Datenflüsse nicht zu riskieren.

## Stabilität

- Debug-Build erfolgreich.
- Installation auf dem Pixel 9 erfolgreich.
- App-Start erfolgreich.
- Logcat-Kurzprüfung zeigte keine Crash-, SQLite-, Room- oder StrictMode-Treffer in den geprüften aktuellen Einträgen.

## Bekannte verbleibende Einschränkungen

- Die gemischte Aktionsrunde zeigt weiterhin UI-Thread-Jank-Spitzen, vor allem bei Suche/Keyboard und schneller Navigation. Die GPU ist dabei nicht der Engpass.
- Der Home-Screen sollte in einer späteren gezielten Änderung vollständig auf eine `LazyColumn` umgestellt werden, damit sehr große Seitenstrukturen nicht komplett im normalen Scroll-Container komponiert werden.
- Für belastbare Vergleiche wären Macrobenchmark-Tests oder ein Baseline-Profile-Modul sinnvoll. Das wurde in diesem Pass bewusst nicht halb fertig integriert.
- Einige ältere sichtbare Strings im Code zeigen noch Kodierungsartefakte in Konsolenausgaben. Das ist separat als Text-/Encoding-Pass sinnvoll, wurde hier aber nicht breit angefasst, um keine unnötigen UI-Regressionen zu erzeugen.

