# Template Final Quality Audit

Stand: 2026-07-11

Geprueft wurden die zuletzt spezialisierten Templates **Projektuebersicht**, **Lernplan** und
**Trainingslog** sowie die gemeinsamen Verbindungen zu Editor, Suche, Recents und Seitenaktionen.
Bestehende Nutzerdaten wurden bei Build und Installation beibehalten.

## Gefundene und behobene Fehler

- Leere vorbereitete Todo-Zeilen wurden im Projekt- und Lernfortschritt als echte Eintraege
  gezaehlt. Fortschritt beruecksichtigt jetzt nur Todos mit gespeichertem Inhalt.
- Leere Listen- und Absatzbloecke der spezialisierten Bereiche zeigten generische Hinweise wie
  `Listenpunkt` oder `Absatz`. `BlockRow` nimmt nun einen kontextbezogenen Text-Hinweis an; die
  Templates zeigen dadurch Blocker-, Material-, Lern-, Trainings- oder Entscheidungsimpulse.
- Die Editoraktion **Duplizieren** erzeugte eine Seite, navigierte wegen eines leeren Callbacks aber
  nicht zur Kopie. Der Editor oeffnet jetzt unmittelbar die erfolgreich erzeugte Kopie.
- **Favorit umschalten** war technisch und zeigte den aktuellen Zustand nicht. Das Menue verwendet
  jetzt `Zu Favoriten hinzufuegen` beziehungsweise `Aus Favoriten entfernen` samt passendem Icon.
- Ein nicht mehr verwendeter Blocktyp-Callback wurde durch den gesamten Editor gereicht. Callback,
  Parameter und die dadurch tote ViewModel-Methode wurden entfernt.
- Veraltete Kommentare sprachen weiterhin von nur drei spezialisierten Templates und doppelte
  Erklaerungen lagen im Repository. Die Kommentare wurden gekuerzt und aktualisiert.

## Verbindungen und Datenfluesse

- Alle template-spezifischen Auswahlwerte schreiben ueber denselben Block-Autosave-Pfad wie der
  normale Editor. Es existiert kein paralleler oder nur optischer Zustand.
- Projektstatus, Trainingstyp, Belastung und Gefuehl werden als echte Blockinhalte gespeichert.
- Projekt- und Lernfortschritt werden direkt aus gespeicherten, nicht leeren Todos berechnet.
- Neue Eintraege in Aufgaben, Meilensteinen, Wiederholungen, Fragen, Material und Trainingsnotizen
  verwenden `addBlockAfter`; Verschieben, Blockaktionen, Suche und Export bleiben dadurch erhalten.
- Neu erzeugte Seiten erscheinen in Recents und ihre Blockinhalte werden von der globalen Suche
  gefunden.

## Grafische und Animationskorrekturen

- Kontextbezogene Leertexte ersetzen generische Editor-Platzhalter in den neuen Arbeitsbereichen.
- Sektionsuebergaenge bleiben auf den kleinen Inhalt der jeweiligen Karte begrenzt und dauern
  140 ms. Bei aktivierter Einstellung fuer reduzierte Animationen wird direkt umgeschaltet.
- Light und Dark Mode verwenden ausschliesslich die bestehenden semantischen Workspace-Farben;
  Akzente werden nur mit niedriger Deckkraft auf lokale Karten angewendet.
- Es gibt keine verschachtelten vertikalen Listen, keine grossen Blur-Flaechen und keine dauerhaft
  laufenden Template-Animationen.

## Performance und Cleanup

- Die Zerlegung in Kopf und Sektionen ist eine lineare `remember`-Berechnung auf der vorhandenen
  Blockliste und wird nur bei Block- oder Layoutaenderungen neu ausgefuehrt.
- Ein pro Recomposition erzeugtes Set fuer die Layouterkennung wurde durch ein `when` ersetzt.
- Fortschrittswerte entstehen aus dem bereits vorhandenen UI-State; es wurden keine Room-Abfragen
  aus Composables und keine Main-Thread-Dateioperationen hinzugefuegt.
- Dynamische Hauptsektionen besitzen stabile Keys in der aeusseren `LazyColumn`.

## Reale Geraetetests

- Debug-Build auf einem Pixel 10 Pro installiert, ohne App-Daten zu loeschen.
- Projektuebersicht aus dem Template-Browser erstellt; Projektraum, Statusauswahl, Zielbild,
  naechster Schritt, Aufgaben, Meilensteine und Bereichsaktionen sichtbar geprueft.
- Lernplan erstellt; Sitzungsfokus bearbeitet, Lerneinheit abgehakt, realen Fortschritt geprueft,
  App-Prozess neu gestartet und Inhalt sowie Checkbox erneut verifiziert.
- Trainingslog erstellt; Typ und Belastung gewaehlt, Zahlenfeld bearbeitet, Gefuehl gewaehlt,
  Bereich ein-/ausgeklappt, App-Prozess neu gestartet und alle Werte erneut verifiziert.
- Einen gespeicherten Lerninhalt ueber die globale Suche gefunden; neue Seiten in Recents geprueft.
- Editor-Aktionsmenue mit Favorit, Duplizieren, Loeschen und Export auf einer spezialisierten Seite
  geoeffnet.
- Finalen Build installiert: Eine Projektseite mit ausschliesslich leeren vorbereiteten Todos zeigt
  `Noch keine Aufgaben oder Meilensteine` statt eines falschen Fortschritts.
- Projektseite zu Favoriten hinzugefuegt und das erneut geoeffnete Menue zeigte unmittelbar
  `Aus Favoriten entfernen`.
- Projektseite im Editor dupliziert; die erzeugte `Projektuebersicht Kopie` wurde direkt geoeffnet
  und behielt das spezialisierte Projektraum-Layout sowie die gespeicherten Inhalte.
- `assembleDebug` lief abschliessend erfolgreich. Alle Lint-Analyseaufgaben liefen durch; nur die
  HTML-Berichterstellung (`lintReportDebug`) scheiterte an einem lokalen Java-MethodHandle-Fehler
  der Android-/JDK-Toolchain, nicht an einem gemeldeten Quellcodebefund.

## Verbleibende Einschraenkungen

- Bereits vor Phase 2 erzeugte Seiten behalten ihren alten generischen Icon-Key und werden nicht
  automatisch migriert. Neue Seiten aus den drei Templates nutzen das spezialisierte Layout.
- Der Auf-/Zuklappzustand der Sektionen ist bewusst nicht persistent; Inhalte und Werte sind es.
- Ein Verlauf ueber mehrere Trainingseinheiten wird ohne belastbare verknuepfte Datengrundlage
  weiterhin nicht angezeigt.
- Verschieben, Papierkorb-Wiederherstellung und Dark-Mode-Umschaltung nutzen unveraenderte gemeinsame
  App-Pfade. Sie wurden in diesem Pass statisch regressionsgeprueft, aber nicht fuer jede der drei
  neu erzeugten Testseiten separat bis zum Ende automatisiert.
- Der lokale Lint-HTML-Report konnte wegen des dokumentierten Toolchainfehlers nicht erzeugt werden;
  die vorgelagerten Lint-Analysen und der vollstaendige Debug-Build waren erfolgreich.
