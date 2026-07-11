# Datenschutz

Workspace ist local-first.

## Lokal gespeicherte Daten

- Seiten, Blöcke, Aufgaben und Datenbanken in Room
- Einstellungen in DataStore
- KI-Chats und Aktionsvorschläge in Room
- Gemini-API-Key verschlüsselt in privaten App-Preferences mit Android Keystore

Diese Daten werden nicht automatisch mit einem eigenen Backend synchronisiert.

## KI-Anfragen

Die App durchsucht den Workspace lokal und sendet für eine Anfrage nur relevante Auszüge an die konfigurierte Gemini-API. Nutzer können einzelne Seiten zusätzlich hervorheben. Verwendete Quellen werden in der Antwort angezeigt.

Bestätigte Schreibaktionen verändern ausschließlich die lokale Workspace-Datenbank. Vorschläge werden vor der Ausführung angezeigt und können abgelehnt oder bearbeitet werden.

## Backups

Exportierte JSON-Backups können private Inhalte enthalten. Bewahre sie entsprechend geschützt auf. Der Gemini-API-Key ist nicht Bestandteil des Backups.
