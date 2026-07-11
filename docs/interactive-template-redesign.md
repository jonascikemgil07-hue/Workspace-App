# Interactive Template Redesign

Stand: 2026-07-10

Diese Iteration betrifft ausschliesslich **Schnelle Notiz**, **Wochenplanung** und
**Aufgaben-Datenbank**. Die Referenzbilder dienten nur als Qualitaetsmassstab fuer klare,
spezialisierte Arbeitsablaeufe; Layouts, Texte und Assets wurden nicht uebernommen.

## Ausgangsproblem

Die drei Vorlagen wurden zwar bereits mit eigenen Farben und ersten Gruppierungen dargestellt,
blieben aber teilweise vom generischen Blockeditor gepraegt. Die Schnelle Notiz konnte Gedanken
nicht direkt einordnen, der Wochenplanung fehlten Arbeitsfortschritt und direkte Zonenaktionen,
und die Aufgaben-Datenbank bot noch keine Prioritaetsfilterung, Sortierung oder Inline-Aenderung
der Prioritaet. Ein alter Erklaer-Callout stand zudem weiterhin vor dem eigentlichen Aufgabenwerkzeug.

## Schnelle Notiz: Capture Space

- Der erste Absatz bleibt der grosse, automatisch fokussierte Schreibbereich.
- Sobald Text vorhanden ist, erscheinen kontextbezogen die echten Aktionen **Als Aufgabe** und
  **Fuer spaeter**. Sie schreiben den Gedanken verlustfrei in den vorbereiteten lokalen Todo- bzw.
  Spaeter-Block; der Ursprungstext wird nicht geloescht.
- Darunter liegen nur zwei ruhige Ziele: **Naechster Schritt** und **Spaeter**. Neue Seiten verwenden
  dafuer Todo + Absatz; vorhandene alte Toggle-Bloecke werden kompatibel als editierbarer Text gezeigt.

Arbeitsablauf: schreiben, bei Bedarf einordnen, weiterarbeiten. Die Vorlage besitzt bewusst weder
Fortschrittsanzeige noch Datenbanksteuerung.

## Wochenplanung: Wochenarbeitsbereich

- Eine kompakte Uebersicht zeigt ausschliesslich reale Werte: erledigte Todos, Gesamtzahl der Todos
  und die Zahl ausgefuellter Termine. Der Fortschrittsbalken wird direkt aus den Blockdaten berechnet.
- Fokus, Prioritaeten, Termine, Aufgaben und Rueckblick bleiben eigenstaendige Zonen. Jede Zone ist
  ein- und ausklappbar; reduzierte Animationen werden respektiert.
- Termine und Aufgaben koennen ueber die Plus-Aktion direkt in ihrer Zone angelegt werden. Die
  neuen Eintraege sind normale persistente Bullet- bzw. Todo-Bloecke und bleiben voll editierbar.
- Der Rueckblick ist jetzt ein echter editierbarer Absatz statt eines Toggles mit technischem
  Platzhaltertext.

Arbeitsablauf: Fokus setzen, reale Wochenlast ueberblicken, Eintraege in der passenden Zone erfassen,
Aufgaben abhaken und die Woche reflektieren.

## Aufgaben-Datenbank: Produktivitaetsbereich

- Das echte Datenbank-Panel ist direkt unter dem Seitentitel die primaere Oberflaeche. Neue Seiten
  erzeugen keinen erklaerenden Dokumentblock mehr; der alte Standard-Callout bestehender Seiten wird
  nur in diesem Template ausgeblendet.
- Schnell-Erfassung erzeugt echte Datenbankeintraege mit eigener Seite.
- Echte Filter: Alle, Offen, Wichtig (offen + Prioritaet Hoch) und Erledigt.
- Sortierung wechselt zwischen Prioritaet/Relevanz und zuletzt geaendert.
- Status und Prioritaet lassen sich direkt an jeder Aufgabe zyklisch aendern. Checkbox, Status,
  Prioritaet, Detailseite sowie Liste, Tabelle und Board verwenden weiterhin dieselben Room-Daten.

Arbeitsablauf: Aufgabe erfassen, relevante Arbeit filtern und sortieren, Eigenschaften inline
pflegen oder fuer Details die vollstaendige Aufgabenseite oeffnen.

## Technische Erweiterungen

- Die vorhandene Icon-basierte Template-Erkennung wurde um ein eigenes `TaskDatabase`-Layout
  erweitert. Es ist keine Room-Migration erforderlich.
- Capture-Aktionen schreiben ueber den bestehenden Block-Update-Pfad.
- Zonen-Erweiterungen nutzen `addBlockAfter`; dadurch bleiben Position, Suche und Editor-Funktionen
  konsistent.
- `cycleItemPriority` aktualisiert die echte Prioritaets-Property innerhalb des bestehenden
  Repository-/Room-Pfads.
- Filterung, Sortierung, Wochenfortschritt und Zonen-Parsing sind kleine lineare Berechnungen mit
  `remember` und stabilen Lazy-Keys. Es gibt keine verschachtelten vertikalen Scroll-Container,
  Blur-Effekte oder Main-Thread-Room-Zugriffe.

## Getestete Interaktionen

Wird nach Build und Geraetetest in dieser Iteration ergaenzt.

## Verbleibende Einschraenkungen

- Ein- und Ausklappzustand der Wochenzonen ist UI-Zustand; Inhalte selbst sind persistent, die
  geoeffnete Zone wird nach einem vollstaendigen Prozessneustart jedoch auf offen zurueckgesetzt.
- Ein bestehender alter Quick-Note-Toggle wird kompatibel als Spaeter-Text dargestellt, aber nicht
  automatisch in einen Paragraph-Block migriert.
- Loeschen einer Aufgabe erfolgt weiterhin ueber ihre vollstaendige Aufgabenseite; das kompakte Panel
  bietet bewusst keine dauerhaft sichtbare Loeschaktion.
