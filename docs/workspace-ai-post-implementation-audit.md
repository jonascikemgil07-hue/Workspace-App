# Workspace-KI: Post-Implementation-Audit

Stand: 11. Juli 2026

## Umfang

Dieser Pass prüft die bestehende Workspace-KI nach dem Funktionsumbau. Es wurden keine neuen großen Fähigkeiten ergänzt. Der Schwerpunkt lag auf Datenkonsistenz, verständlichen Zuständen, kleinen Android-Layouts, Tastatur- und Sheet-Verhalten, Coroutine-Cancellation sowie begrenzten Datenmengen.

## Gefundene grafische und Usability-Probleme

- Das Eingabefeld war außen fest auf 82 dp begrenzt, obwohl es intern mehrere Zeilen erlaubte. Lange Fragen konnten dadurch nicht sauber wachsen.
- Ein Klick-Handler auf dem gesamten Eingabe-Container fing Taps auf Kontext, Suche und Einstellungen ab und öffnete stattdessen die Tastatur.
- Nach dem Öffnen eines Kontext- oder Modell-Sheets blieb das Textfeld fokussiert. Nach dem Schließen erschien die Tastatur erneut.
- Nach dem Absenden blieb die Tastatur offen und verdeckte bei langen Aktionskarten Vorschau und Bestätigung.
- Drei Aktionsbuttons in einer Zeile konnten auf kleinen Screens oder bei langen Fehlertexten überlaufen.
- Der neue gleichbreite Buttonstil schob im Bearbeitungsdialog vorübergehend die Speichern-Aktion aus dem sichtbaren Bereich.
- Ein neu angelegter Chat konnte für einen Frame öffnen und sofort wieder zur Liste springen, wenn der Room-Flow den Datensatz noch nicht ausgestrahlt hatte.
- Technische Blocknamen wie `Heading2` konnten in der Vorschau erscheinen.
- Unvollständige Modellvorschläge zeigten teilweise technische Validierungsbegriffe.

## Umgesetzte UI-Korrekturen

- Das Eingabefeld wächst jetzt kontrolliert von 82 bis 166 dp und unterstützt bis zu vier sichtbare Zeilen.
- Nur das eigentliche Textfeld übernimmt Fokus. Kontext, Suche und Einstellungen besitzen wieder unabhängige Touch-Ziele.
- Fokus und Tastatur werden vor Sheet-, Such- und Einstellungswechseln sowie beim Absenden aufgeräumt.
- Aktionskarten verwenden eine volle Primäraktion und zwei gleich breite Sekundäraktionen. Im Bearbeitungsdialog sind Abbrechen und Speichern ebenfalls stabil gleich breit.
- Blocktypen werden über die vorhandenen deutschen Anzeigenamen dargestellt.
- Quellenchips bleiben kompakt, horizontal scrollbar und auf 260 dp begrenzt; lange Titel und Pfade werden mit Ellipsis dargestellt.
- Kontext- und Modell-Sheets schließen per Wischgeste nur über den oberen Griff. Direkte Aktionen wie Fertig oder Modellauswahl schließen kontrolliert.
- Bei reduzierten Animationen entfallen die programmgesteuerten Sheet-Schließanimationen und der Chat scrollt unmittelbar.

## Animation und Zustandswechsel

- Die Expert-Thinking-Anzeige animiert nur Alpha und eine kleine Skalierung der drei Punkte. Bei reduzierten Animationen bleibt sie statisch.
- Das automatische Scrollen nutzt stabile Nachrichten-Keys. Bei reduziertem Motion-Modus wird nicht animiert.
- Das Eintreffen einer separat gespeicherten Aktionskarte löst einen eigenen, einmaligen Scrollschritt aus; die Animation startet nicht bei normalem Listenscrollen neu.
- Kontext- und Modellauswahl behalten die kurze Material-Sheet-Bewegung, solange reduzierte Animationen nicht aktiv sind.
- Große Crossfades, Blur-Effekte, Canvas-Animationen und Animationen kompletter Chatlisten werden nicht verwendet.

## Performance- und Coroutine-Korrekturen

- Laufende HTTP-Verbindungen werden bei Coroutine-Cancellation aktiv getrennt. Verlassen des Chats wartet nicht mehr bis zum Read-Timeout.
- `CancellationException` wird im Client und Repository weitergereicht und nicht als normale Fehlermeldung gespeichert.
- Beim Verlassen der KI-Route wird nur die aktive Leseanfrage abgebrochen. Eine bereits bestätigte lokale Aktion wird in einem kurzen nicht abbrechbaren Abschnitt vollständig abgeschlossen und ihr Status gespeichert.
- JSON-Parsing, Proposal-Normalisierung und Room-Entity-Mapping laufen auf `Dispatchers.Default`; Netzwerkzugriffe laufen auf `Dispatchers.IO`.
- Die Chat-Abfrage liefert jetzt wirklich die neuesten 80 Nachrichten statt versehentlich der ältesten 80.
- Beobachtete Vorschläge sind auf die neuesten 80 begrenzt; für den Prompt werden nur 40 aktuelle Vorschlagszustände geladen.
- Ausgewählte Blöcke werden mit einer gebündelten `IN`-Abfrage geladen statt mit bis zu 40 Einzelabfragen.
- Die Traversierung von Unterseiten beendet sich am gesetzten Limit.
- Retrieval bleibt auf höchstens 12 Dokumente und ein Zeichenbudget begrenzt. Es wird kein kompletter Workspace-Inhalt für eine Anfrage geladen.
- Schnelle Mehrfachtaps auf eine Proposal-Aktion werden pro Action-ID blockiert. Die getestete doppelte Bestätigung erzeugte nur eine lokale Transaktion.
- Parallele Taps auf Neuer Chat werden durch einen einzelnen Creation-Job zusammengeführt.
- Die Route wartet beim neuen Chat nicht mehr fälschlich auf einen bereits im UI-State sichtbaren Room-Datensatz; der Chat bleibt während der ersten Emission stabil geöffnet.

## Funktionale Korrekturen

- Ohne API-Key wird keine Ladephase gestartet und die eingegebene Frage bleibt erhalten.
- Schreibvorschläge unterscheiden jetzt im Prompt ausdrücklich zwischen gesamtem `actionType` und erlaubten `kind`-Werten. Unbekannte oder erfundene Aktionen bleiben weiterhin strikt abgelehnt.
- Validierungsfehler werden in ruhigem Deutsch dargestellt; Roh-JSON und Service-Antworten werden nie angezeigt.
- API-Fehler sind nach ungültigem Key, Timeout, Limit, Serverfehler und allgemeiner Ablehnung getrennt formuliert.
- Applying-Zustände aus einem unterbrochenen Prozess werden beim nächsten Start als fehlgeschlagen markiert; es wird kein Erfolg vorgetäuscht.
- Schreiben und Undo bleiben jeweils Room-Transaktionen. Zielseiten, Blöcke, Datenbankeinträge und Properties werden vor dem Schreiben erneut validiert.
- Verwendete Quellen werden weiterhin gegen den tatsächlich bereitgestellten lokalen Kontext gefiltert.

## Aufgeräumter Code

- Veraltete Prompt-Funktion und ungenutzte Context-/Progress-Zustände entfernt.
- Doppelte Sheet-Griffe durch die zentrale `SheetHandle`-Komponente ersetzt.
- Technische JSON-Fehler zentral in nutzerfreundliche Meldungen übersetzt.
- Modell-, Nachrichten- und Proposal-Flows granulär gehalten; keine zweite konkurrierende Chat-State-Struktur ergänzt.
- Debug-Logs, API-Key-Ausgaben und technische Placeholder wurden im KI-Pfad nicht gefunden.

## Physisch getestetes Gerät

- Google Pixel 10 Pro, Android, 1080 x 2410 px
- Installation als Debug-Update mit `adb install -r -t`; App-Daten und gespeicherter API-Key wurden nicht gelöscht.
- Primärer Test über Wireless ADB. Der konfigurierte Emulator war während dieses Passes offline.

## Vollständig auf dem Pixel getestet

- Prozessneustart, Datenbanköffnung und vorhandener Chatverlauf ohne Crash
- neuen Chat anlegen und unmittelbar stabil geöffnet halten
- Schnell-Modus mit echter allgemeiner Anfrage
- Expert-Modus mit Thinking-Zustand
- lokale Workspace-Suche nach der Seite Trainersitzung
- Antwort mit tatsächlich verwendeter Quelle und Pfad
- Quelle öffnen und sauber zum Chat zurückkehren
- mehrzeilige Eingabe mit geöffneter Tastatur
- Tastatur wird nach Senden geschlossen; Ladezustand und Expert-Thinking bleiben vollständig sichtbar
- Kontext- und Modell-Sheet, Griff-Geste, Fertig-Aktion und Fokusverhalten
- strukturierte Seite als Vorschlag erzeugen
- Vorschau auf- und zuklappen
- Bearbeitungsdialog öffnen und schließen
- doppelt schnell auf Übernehmen tippen
- erzeugte Seite Testnotiz mit Teilnehmer- und Notizblöcken öffnen
- zum Chat zurückkehren und Undo ausführen
- globale Suche nach Undo: kein Treffer für Testnotiz
- Vorschlagsstatus nach Navigation und Prozessneustart
- Light Mode, Dark Mode und reduzierte Animationen; danach Rückkehr zu Systemmodus und ursprünglicher Motion-Einstellung
- normale Startseite, globale Suche und Seiteneditor als Regression-Smoke-Test

## Teilweise oder nicht destruktiv provoziert

- Fehlender API-Key: Codepfad und UI-Zustand geprüft, aber der reale gespeicherte Schlüssel wurde auf dem Gerät nicht entfernt.
- Ungültiger API-Key: Fehlermapping geprüft, nicht mit Überschreiben des realen Schlüssels provoziert.
- Offline, Timeout und API-Limit: Fehler- und Cancellation-Pfade geprüft; der Offlinefall wurde wegen der einzigen Wireless-ADB-Verbindung nicht absichtlich ausgelöst.
- Gelöschte Quelle, ungültige Action-ID, fehlender Zielblock, unbekannter Aktionstyp und ungültiges JSON: lokale Validierung geprüft; nicht alle Varianten wurden mit manipulierten Produktionsdaten auf dem Gerät erzeugt.
- Erzwungener Fehler mitten in einer Room-Transaktion wurde nicht durch Datenbankmanipulation provoziert. Transaktionsgrenzen und Fehlerstatus wurden im Code geprüft.
- Favoriten, Papierkorb, Templates und alle Datenbank-Property-Typen wurden in diesem isolierten Cleanup nicht erneut vollständig durchgespielt; ihre bestehenden Flows wurden nicht geändert.

## Verbleibende Einschränkungen

- Retrieval arbeitet bewusst lexikalisch und lokal; Embeddings oder semantischer Index sind nicht vorhanden.
- Der Kontextmodus Ausgewählte Blöcke ist technisch vorhanden, aber nur erreichbar, wenn der aufrufende Editor echte Blockauswahl liefert.
- Antworten werden aktuell nach Abschluss der HTTP-Anfrage angezeigt; echtes Token-Streaming ist nicht implementiert.
- Undo ist für bestätigte lokale Aktionen gespeichert. Ein automatisches Wiederholen von Undo über konfliktbehaftete spätere Nutzeränderungen wird bewusst nicht erzwungen.
- Sehr große Workspace-Picker zeigen Seitenmetadaten in einer LazyColumn, besitzen aber noch keine eigene Suche oder Paging-Oberfläche.
