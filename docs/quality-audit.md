# Quality Audit

Stand: 2026-06-21

## Visuelle Verbesserungen

- Die KI-Antworten wirken weniger wie ein klassischer Messenger: Nutzerfragen bleiben kompakt, Assistenzantworten laufen ruhiger in voller Breite wie Editor-Inhalt.
- Die KI-Aenderungsvorschau zeigt nun Original und Vorschlag klar getrennt, damit Aenderungen vor dem Uebernehmen verstaendlich bleiben.
- Der Papierkorb ist in den Einstellungen als ruhiger, textorientierter Bereich umgesetzt: dezente Zeilen, kleine Dokument-Icons, klare Wiederherstellen- und Loeschen-Aktionen.
- Der Markdown-Export haengt im bestehenden Editor-Menue und nutzt die vorhandene Bottom-Sheet-Sprache, ohne neue laute CTA-Flaechen einzufuehren.
- Die bestehende helle Workspace-Optik, Off-White-Flaechen, feine Linien und monochrome Icons wurden beibehalten.

## Funktionale Verbesserungen

- Top-Level-Navigation nutzt `launchSingleTop`, `restoreState` und ein `popUpTo`, damit Home, Suche, KI, Aktivitaet und Einstellungen nicht mehrfach unnoetig im Backstack liegen.
- Der Papierkorb ist funktional erweitert:
  - geloeschte Seiten werden als Trash-Liste angezeigt,
  - Seiten koennen wiederhergestellt werden,
  - Seiten koennen endgueltig geloescht werden,
  - Unterseiten werden rekursiv mitbehandelt.
- Einzelne Seiten koennen aus dem Editor als Markdown-Datei exportiert werden.
- Die Suche bleibt lokal und nutzt weiter Seitentitel, Blocktexte und Datenbankeintraege.
- Favoriten, zuletzt verwendete Seiten, Editor-Autosave, Datenbanken, Backup-Export/-Import und KI-Einstellungen bleiben unangetastet.

## Performance-Massnahmen

- Die Suchansicht wurde von einer voll scrollenden `Column` auf `LazyColumn` mit stabilen Keys umgestellt.
- Das Such-Debouncing wurde von 120 ms auf 220 ms angehoben, um Room-Abfragen beim Tippen zu beruhigen.
- Die Home-Seitenstruktur wird nun einmal zu flachen Tree-Zeilen aufbereitet, statt pro Ebene wiederholt die komplette Seitenliste zu filtern.
- Das Kanban-Board gruppiert Datenbankeintraege einmal per `remember(items)` nach Status, statt fuer jede Spalte neu zu filtern.
- Gradle/Kotlin-Build-Stabilitaet wurde verbessert:
  - KSP2 ist deaktiviert, damit Room stabiler verarbeitet wird.
  - Kotlin kompiliert in-process, damit der separate Kotlin-Daemon nicht haengen bleibt.
  - Gradle nutzt eine konservativere JVM-JIT-Einstellung.

## Durchgefuehrte Tests

- `assembleDebug` vor den Aenderungen: erfolgreich.
- `assembleDebug` nach den Aenderungen: erfolgreich.
- `testDebugUnitTest`: erfolgreich, aktuell ohne vorhandene Unit-Testquellen (`NO-SOURCE`).
- Emulator-Start wurde mit dem vorhandenen `Pixel_9`-AVD versucht.

## Behobene Fehler

- Ein fehlender Compose-Import im neuen Papierkorb-UI wurde behoben.
- Der Build-Haenger wurde auf Room/KSP und Kotlin-Daemon-Verhalten eingegrenzt und durch stabilere Gradle-/KSP-Konfiguration umgangen.
- Der Build konnte danach reproduzierbar erfolgreich abgeschlossen werden.

## Verbleibende Einschraenkungen

- Ein Laufzeitsmoke im Emulator konnte lokal nicht abgeschlossen werden, weil der Android Emulator Hypervisor Driver auf dieser Maschine nicht installiert ist.
- Es gibt noch keine committed UI- oder Repository-Tests; der Test-Task laeuft sauber, meldet aber `NO-SOURCE`.
- Der Papierkorb stellt eine geloeschte Seitenstruktur rekursiv wieder her; eine feinere Auswahl einzelner Unterseiten kann spaeter ergaenzt werden.
- Die KI-Funktionen setzen weiterhin einen gueltigen Gemini-Key und Netzwerk voraus. Ohne Key bleibt die App lokal nutzbar.
- Erweiterte Datenbank-Views, echte Drag-and-Drop-Board-Interaktionen und Dark-Mode-Feinschliff bleiben sinnvolle naechste Schritte.
