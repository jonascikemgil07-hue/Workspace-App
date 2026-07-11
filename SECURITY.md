# Sicherheit

Bitte melde Sicherheitsprobleme nicht in einem öffentlichen Issue.

Nutze stattdessen GitHubs Funktion **Report a vulnerability** im Bereich **Security** des Repositories. Veröffentliche keine API-Keys, privaten Workspace-Inhalte oder exportierten Datenbanken.

## Unterstützte Versionen

Aktuell wird nur die neueste veröffentlichte Version unterstützt.

## Umgang mit Geheimnissen

- Gemini-API-Keys gehören ausschließlich in die Einstellungen der installierten App.
- `local.properties`, Keystores, Signaturdateien und Datenbank-Dumps sind in Git ausgeschlossen.
- GitHub Actions benötigt für Debug-Releases keine privaten Signatur-Secrets.
