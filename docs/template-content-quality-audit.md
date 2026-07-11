# Template Content Quality Audit

Datum: 2026-06-29

## Ausgangslage

- Viele Vorlagen wirkten vorher wie dieselbe Seite mit anderer Ueberschrift.
- Inhalte bestanden zu oft aus generischen Todos, leeren Bloecken oder austauschbaren Abschnittsfolgen.
- Habit Tracker und Tagesreflexion fehlten als eigene Seitentemplates im Enum und damit auch im produktiven Erzeugungspfad.
- Die eigentlichen Browser-Karten waren bereits kuratiert, aber die erzeugten Seiten loesten den versprochenen Zweck noch nicht klar genug ein.
- Datenbankvorlagen und einfache Seitentemplates waren inhaltlich nicht deutlich genug getrennt.

## Umgesetzte Strukturunterschiede

- `Schnelle Notiz` ist bewusst leicht geblieben: ein grosser Einstiegsimpuls, ein naechster Schritt und ein spaeterer Pruefbereich.
- `Aufgabenliste` trennt Heute, Diese Woche und Spaeter und startet mit einem Fokus-Hinweis statt mit einer normalen Notizstruktur.
- `Wochenplanung` kombiniert Wochenfokus, drei wichtigste Dinge, Termine, Aufgabenbereiche, Nicht-vergessen und Rueckblick.
- `Habit Tracker` hat eine wochenbezogene Check-in-Struktur mit wenigen Gewohnheiten und Rueckblick, bleibt aber ohne Pseudo-Datenbank.
- `Projektuebersicht` dient als Projektraum mit Ziel, Kontext, Status, naechsten Schritten, offenen Punkten, Entscheidungen und Notizen.
- `Projektplan` ist staerker auf Umsetzung, Meilensteine, Risiken und Reviews ausgerichtet.
- `Lernplan` folgt einem Lernfluss aus Thema, Lernziel, Inhalten, Material, Fragen, Aufgaben, Wiederholung und Deadline.
- `Trainingslog` dokumentiert Einheit, Belastung, Gefuehl, Erkenntnisse und die naechste geplante Einheit.
- `Tagesreflexion` nutzt ruhige Reflexionsfragen ohne kitschige oder therapeutisch uebertriebene Sprache.
- `Meeting-Notiz` ist sachlich aufgebaut: Thema, Teilnehmer, Agenda, Notizen, Entscheidungen, naechste Schritte und Zustaendigkeiten.

## Template-spezifische Flows

- Einfache Erfassungsflows nutzen Paragraphen, Callouts, Todo-Bloecke, Listen und Toggles direkt im Editor.
- Wiederkehrende Planungsvorlagen nutzen andere Abschnittsreihenfolgen, damit Wochenplanung, Aufgabenliste und Projektplan nicht gleich wirken.
- Habit Tracker ist absichtlich eine lokale Seitenstruktur, weil der vorhandene Datenbanktyp keine stabile, spezifische Wochenmatrix fuer Gewohnheiten bietet.
- Aufgaben-Datenbank und Freie Datenbank bleiben die einzigen Templates, die bewusst Datenbanklogik anklingen lassen, weil dort Status, Eigenschaften, Ansichten und Eintraege wirklich Sinn ergeben.
- Alle erzeugten Seiten bleiben normale editierbare Editor-Seiten und werden ueber den bestehenden Repository-Pfad erstellt.

## Ueberarbeitete Texte

- Alle sichtbaren Template-Inhalte wurden auf Deutsch formuliert.
- Generische Texte wie `Todo 1`, `Sample item`, `Description`, `Type here` oder englische Hilfetexte wurden in den neuen Template-Inhalten vermieden.
- Texte sind kurz gehalten, damit sie hilfreich sind, aber wenig Loeschaufwand verursachen.
- Tonalitaet: ruhig, konkret, bearbeitbar. Beispiele sind `Was ist heute wirklich wichtig?`, `Worum geht es?`, `Naechster sinnvoller Lernschritt` und `Was moechtest du aus dieser Woche mitnehmen?`.

## Performance- und Konsistenzmassnahmen

- Die erzeugten Template-Bloecke kommen aus einer zentralen `productiveTemplateSpecs`-Quelle statt aus mehrfach gepflegten Listen.
- Jede Vorlage erzeugt eine deterministische Liste einfacher Blocktypen ohne schwere Bild- oder Layoutoperationen.
- Neue Template-Typen sind im Browser-Katalog, im Template-Enum, im Datenbank-Template-Katalog und in den Icon-Zuordnungen abgedeckt.
- Bestehende Room-/Repository-Pfade fuer Seitenerstellung, Recents, Suche und Favoriten wurden nicht umgebaut.
- Keine neue Main-Thread-Datenbankarbeit und keine neue teure visuelle Berechnung wurden eingefuehrt.

## Getestete Ablaeufe

- `:app:assembleDebug` nach den Codeaenderungen erfolgreich ausgefuehrt.
- Debug-APK auf dem angeschlossenen Android-Geraet installiert.
- Template-Browser geoeffnet und neue Template-Liste mit 13 Vorlagen geprueft.
- `Habit Tracker` manuell gesucht, Detailseite geoeffnet, Vorlage verwendet, erzeugte Seite geprueft und Check-in-Todo angetippt.
- Batch-UI-Test fuer `Schnelle Notiz`, `Aufgabenliste`, `Wochenplanung`, `Projektuebersicht`, `Lernplan`, `Tagesreflexion` und `Meeting-Notiz`: suchen, Detailseite oeffnen, Vorlage verwenden, erzeugte Seite anhand erwarteter Inhalte pruefen.
- `Trainingslog` nach einem uneindeutigen Suchtreffer erneut mit `sport` gesucht, erstellt und anhand `Trainingseinheit` sowie `Wie hat es sich angefuehlt?` geprueft.
- App neu gestartet; Home zeigte weiter erzeugte Seiten in `Kuerzlich verwendet` und der privaten Seitenstruktur.
- Globale Suche fand erzeugte Seiten wie `Lernplan` und `Tagesreflexion`.
- Editor-Menue geoeffnet und `Favorit umschalten` fuer eine erzeugte Seite ausgefuehrt; die Home-Struktur blieb danach stabil.
- Lange Template-Seiten wurden im Editor gescrollt und ohne sichtbaren Layout-Abbruch geprueft.

## Testartefakte

- `outputs/template-content-browser.png`
- `outputs/template-content-habit-search.png`
- `outputs/template-content-habit-detail.png`
- `outputs/template-content-habit-page.png`
- `outputs/template-after-restart-home.png`
- `outputs/window-template-search-learning.xml`
- `outputs/window-template-search-journal.xml`
- `outputs/window-home-after-fav.xml`

## Bekannte Einschraenkungen

- Der Habit Tracker ist noch kein echter tabellarischer Wochen-Tracker; er ist bewusst als stabile Seitenstruktur umgesetzt.
- Der Favoriten-Toggle wurde im Editor-Menue ausgefuehrt, aber die Home-Ansicht zeigt im aktuellen sichtbaren Bereich keinen klaren Text-Indikator fuer Favoriten.
- Die ADB-Batchsuche ist bei sehr allgemeinen Suchbegriffen wie `lauf` uneindeutig; deshalb wurde `Trainingslog` mit einem eindeutigeren Begriff erneut getestet.
- Die in den Tests erzeugten Seiten wurden im App-Datenbestand belassen, weil keine Datenbereinigung angefordert war.
- Die naechste Phase kann spezifischere Datenbank-/Property-Strukturen fuer echte Tracker oder tabellarische Vorlagen nachziehen.
