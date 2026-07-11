# Workspace-KI: Architektur und Qualitätsprüfung

Stand: 10. Juli 2026

## Ziel und Identität

Die KI ist als Assistent innerhalb des lokalen Workspaces modelliert, nicht als allgemeiner Chatbot. Der zentrale Systemkontext liegt in `WorkspaceAiPromptCatalog`; die tatsächlich verfügbaren Lese- und Schreibfunktionen werden ausschließlich aus `WorkspaceAiCapabilityRegistry` abgeleitet. Der Prompt beschreibt Seiten, Blöcke, Unterseiten, Datenbanken, Property-Typen, Datenschutz, Grenzen, Konfliktverhalten und Bestätigungsregeln.

Vor der Implementierung wurden die aktuellen offiziellen Google-Unterlagen geprüft:

- [Textgenerierung und systemInstruction](https://ai.google.dev/gemini-api/docs/generate-content/text-generation)
- [Structured Outputs](https://ai.google.dev/gemini-api/docs/generate-content/structured-output)
- [Function Calling](https://ai.google.dev/gemini-api/docs/function-calling)
- [Thinking](https://ai.google.dev/gemini-api/docs/generate-content/thinking)
- [Gemini 3.1 Flash-Lite](https://ai.google.dev/gemini-api/docs/models/gemini-3.1-flash-lite)
- [Tokenzählung](https://ai.google.dev/gemini-api/docs/tokens)

`systemInstruction` wird getrennt vom Nutzerprompt an `generateContent` gesendet. Function Calling wurde bewusst nicht als direkter Schreibkanal verwendet: Google beschreibt Funktionsaufrufe als Aufforderung an die App; die App bleibt für Prüfung und Ausführung verantwortlich. Alle Schreibaktionen bleiben daher lokale, bestätigungspflichtige Proposals.

## Capability Registry

Die Registry unterscheidet `Read` und `WriteWithConfirmation`. Sie enthält benötigte Eingaben, Rückgabedaten, Reversibilität und Destruktivität.

Lesend unterstützt sind Suche, Seiten, Unterseiten, Blöcke, Datenbanken, Schemas und Einträge. Schreibend unterstützt sind neue Seiten, strukturierte Seiten, neue oder ersetzte Blöcke, Titel, Aufgaben/Datenbankeinträge, Properties, Verschieben sowie Block- und Seitenlöschung.

Generierbare Blocktypen sind bewusst auf stabile Editor-Typen begrenzt. Bilder und ChildPage-Blöcke werden nicht aus KI-Daten erzeugt. IDs, Blocktypen, Datenbanken und Properties werden vor Speicherung erneut gegen Room validiert.

## Retrieval-Pipeline

1. Die Nutzerfrage wird lokal in begrenzte Suchbegriffe zerlegt; häufige Funktionswörter werden entfernt.
2. Explizite Seiten, Blöcke oder Datenbanken erhalten Vorrang.
3. Bei Workspace-Suche werden mehrere begrenzte Room-Abfragen über Titel, Blöcke und Property-Werte ausgeführt.
4. Treffer werden anhand direkter Titel-/Textübereinstimmung, Rang und Aktualität bewertet.
5. Maximal zwölf Kandidaten werden geladen; pro Seite und Anfrage gelten Zeichenlimits.
6. Kontext enthält Seite, Pfad, Block-ID, Blocktyp, Check-Status, Datenbankname, Item-/Property-IDs und Schema.
7. Doppelte Seiten werden entfernt. Der gesamte Workspace wird nie pauschal übertragen.
8. Fordert die erste Antwort begründet mehr Kontext an, ist genau ein weiterer lokaler Retrieval-Schritt erlaubt.

Unterseiten sind über die globale Suche auffindbar. Im Modus „Aktuelle Seite“ werden zusätzlich verschachtelte Unterseiten begrenzt berücksichtigt. Es gibt aktuell keine Embeddings; die Suche bleibt nachvollziehbar, lokal und sparsam.

## Kontext und Gespräch

Verfügbare Modi sind aktuelle Seite, ausgewählte Blöcke, bestimmte Seiten, bestimmte Datenbank, relevante Workspace-Inhalte und kein Workspace-Kontext. Ausgewählte Seiten können einzeln entfernt werden. „Relevante Workspace-Inhalte“ bedeutet lokale Suche, nicht Upload aller Dokumente.

Die letzten zwölf fehlerfreien Nachrichten werden als Gemini-History gesendet. Ältere Nachrichten werden lokal zu einem auf 2.000 Zeichen begrenzten Digest aus Rollen, Kernausschnitten und Proposal-Status verdichtet. Bestätigte, abgelehnte, fehlgeschlagene und rückgängig gemachte Vorschläge bleiben dadurch im Folgekontext sichtbar.

## Quellenmodell

Die erste strukturierte Antwort gibt `grounding`, Unsicherheit und die tatsächlich verwendeten `usedSourcePageIds` zurück. Nur diese lokal validierten IDs werden als Quellen angezeigt. Ein Quellenchip zeigt Titel, vollständigen Seitenpfad und optional den Datenbanknamen; ein Tap öffnet die Seite.

`Workspace`, `Inference`, `General` und `Uncertain` unterscheiden direkte Workspace-Aussagen, Schlussfolgerungen, allgemeine Antworten und Unsicherheit. Bei allgemeiner Antwort werden keine lokalen Quellen behauptet.

## Strukturierte Antworten und Proposals

Wegen der dokumentierten Komplexitätsgrenze für Gemini-JSON-Schemas verwendet die Integration zwei kontrollierte Schritte:

1. Ein kleines Structured-Output-Schema erzeugt Antwort, Grounding, Quellen-IDs, Retrieval-Bedarf und `wantsAction`.
2. Nur bei ausdrücklicher Schreibabsicht folgt ein separates, kleines Proposal-Schema. Verschachtelte Änderungen werden als JSON-Strings transportiert und danach strikt mit `org.json`, typsicheren Kotlin-Modellen und Room-Lookups validiert.

Das persistierte `WorkspaceAiProposal` enthält Action-ID, Typ, Erklärung, betroffene Seiten/Blöcke, Quellen, Vorschau, Dokumentplan, Teiländerungen, Risiko, Destruktivität, Undo-Fähigkeit und Status. Lokale Action- und Change-IDs werden nicht blind aus Modelldaten übernommen. Harmlose Formatvarianten werden normalisiert; unbekannte Aktionen, explizit unbekannte Blocktypen und erfundene Ziel-IDs werden verworfen.

Für strukturierte Dokumente existiert ein `AiDocumentPlan` mit Titel, Zweck, Parent, validierten Blöcken und Quellen. Fehlt nur der redundante Plan, darf er aus bereits validierten `CREATE_PAGE`-/`ADD_BLOCK`-Schritten rekonstruiert werden.

## Bestätigung und Bearbeitung

Proposals erscheinen als eigene Chatkarte mit Erklärung, Risikostatus, betroffenen Objekten, aufklappbarer Vorschau und Vorher/Nachher-Text für präzise Änderungen. Nutzer können Teiländerungen auswählen, Text bearbeiten, übernehmen oder ablehnen.

Statuswerte werden in Room gespeichert: `Proposed`, `Applying`, `Applied`, `Rejected`, `Undone`, `Failed`. Nach Erfolg bietet die Karte „Öffnen“ und „Rückgängig“. Nach Ablehnung oder Undo bleibt der Verlauf transparent erhalten. Beim Neustart wird ein unterbrochener `Applying`-Status als fehlgeschlagen markiert, statt eine Ausführung vorzutäuschen.

## Transaktionen und Undo

Alle ausgewählten Teiländerungen laufen in einer Room-Transaktion. Vor jeder Mutation wird eine inverse Undo-Operation erfasst. Unterstützt sind:

- neu erzeugte Seiten/Einträge dauerhaft wieder entfernen
- hinzugefügte Blöcke entfernen
- ersetzte oder gelöschte Blöcke vollständig wiederherstellen
- Titel, Parent und Sortierung wiederherstellen
- gelöschte Seitenbäume aus dem Papierkorb zurückholen
- vorherige Datenbank-Property-Werte wiederherstellen oder neu erzeugte Werte entfernen

Ein Fehler rollt die gesamte Transaktion zurück. Es bleiben keine halben Seiten zurück. Status und Fehlermeldung bleiben im Chat, damit ein korrigierter Vorschlag erneut versucht werden kann.

## Datenschutz, Fehler und Performance

API-Key und Workspace-Daten werden nicht geloggt. Nur ausgewählte, begrenzte Ausschnitte werden an Gemini gesendet. Room-Abfragen laufen suspendiert; Treffer, Blöcke, Kontextzeichen, History und Agentenschritte sind hart begrenzt. Es gibt keine vollständige Workspace-Ladung, keine Endlosschleife und keine automatische Schreibaktion.

Die UI nutzt stabile Lazy-Keys für Chats, Nachrichten, Proposals, Teiländerungen, Seiten und Datenbanken. Fortschrittstexte entsprechen realen Phasen. Expert Thinking wird nur während der Antwortphase animiert; reduzierte Animationen schalten den Puls ab.

API-Key-, Netzwerk-, Timeout-, Limit-, Modell-, Schema- und Validierungsfehler werden verständlich behandelt. Bei ungültigem Proposal wird nichts geschrieben und die lokale Ablehnungsregel kurz genannt.

## Tatsächlich getestete Abläufe

Vollständig auf einem Pixel 10 Pro getestet:

- Installation per `adb install -r -t` ohne Löschen der App-Daten
- Room-Migration 4 auf 5 und App-Neustart ohne Crash
- allgemeine Expert-Frage ohne verwendete Workspace-Quelle
- lokale Suche nach „Trainersitzung“ mit korrekter Antwort und öffnendem Quellenpfad
- semantisch unvollständige Proposal-Antwort: sicher verworfen, keine Mutation
- strukturierte Seitenerstellung als Proposal
- Proposal ablehnen
- Proposal bestätigen, Seite mit mehreren Blöcken öffnen
- bestätigte Erstellung rückgängig machen
- globale Suche nach Undo: erzeugte Seite nicht mehr vorhanden
- Chat- und Proposal-Status über Navigation und wiederholte App-Installationen erhalten
- Kontextblatt, Quelle, Vorschau und lange Proposal-Karte auf dem echten Display geprüft

Build-Prüfungen:

- `:app:compileDebugKotlin` erfolgreich
- `:app:lintDebug :app:assembleDebug` erfolgreich
- nach den letzten Parserkorrekturen wiederholte `:app:assembleDebug`-Builds erfolgreich

Teilweise oder noch nicht vollständig auf dem Gerät getestet:

- Bearbeitungsdialog wurde kompiliert und visuell abgedeckt, aber nicht mit jeder Change-Art gespeichert.
- Datenbanklesen ist über die lokale Suche implementiert; Property-Schreibaktionen wurden nicht mit jeder Property-Art ausgeführt.
- Fehlender API-Key wurde über den vorhandenen UI-/Repository-Pfad geprüft, aber auf dem Testgerät nicht entfernt, um den gespeicherten Schlüssel nicht zu verändern.
- Offline-, Timeout- und Rate-Limit-Texte sind implementiert; Mobilfunk/WLAN wurden auf dem privaten Gerät nicht absichtlich abgeschaltet.

## Bekannte Einschränkungen

- Der Editor besitzt noch keine Block-Mehrfachauswahl. `SelectedBlocks` ist technisch angebunden, wird aber erst mit dieser Auswahl vollständig erreichbar.
- Retrieval ist lexikalisch und aktualitätsgewichtet, nicht semantisch per Embedding.
- Der Langzeit-Digest ist deterministisch und knapp, keine zusätzliche KI-Zusammenfassung.
- Antworten werden nicht gestreamt.
- Die bestehenden direkten Editor-KI-Aktionen verwenden weiterhin ihren kleineren, separaten Vorschlagsfluss.
- Komplexe Datenbank-Mehrfachänderungen sind implementiert, benötigen aber weitere reale Gerätetests mit allen Property-Typen.
- Vorher/Nachher ist für Block- und Titeländerungen vollständig; neue Seiten zeigen naturgemäß nur den geplanten Nachher-Zustand.
