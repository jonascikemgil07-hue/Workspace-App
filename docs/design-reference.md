# Workspace Design Reference

Workspace orientiert sich an einer ruhigen mobilen Workspace-App: viel Weissraum, klare Informationshierarchie, grosse Touch-Flaechen und dezente Linien statt schwerer Material-Dashboard-Optik.

## Visuelle Sprache

- Hintergrund: warmes Off-White (`#FAF9F7`), nicht klinisch weiss.
- Flaechen: fast weiss (`#FFFEFC`) mit sehr heller Umrandung, kaum Schatten.
- Text: fast schwarz (`#2B2A28`) für primäre Inhalte, zurückhaltendes Grau für Meta-Informationen.
- Linien: sehr hell und funktional, nur zur Orientierung.
- Formen: Pills und Bottom-Sheets duerfen grosszuegig gerundet sein; Cards bleiben subtil und ruhig.
- Icons: monochrome Outline-Icons, keine bunten Dashboard-Kacheln.

## Layout-Prinzipien

- Home startet direkt als Workspace, nicht als Landingpage.
- Obere Navigation ist pillenartig und reduziert: Profil/Workspace, Home, KI, Aktivität.
- Wichtige Inhalte stehen in klaren Gruppen: "Kürzlich verwendet", "Privat", Vorlagen.
- Seitenhierarchie ist scannbar, mit Plus- und Kontextaktionen direkt in der Zeile.
- Editorseiten haben grosse Titel, eine ruhige Breadcrumb-Pill und sehr wenig Chrome.
- Suche ist eine eigene reduzierte Fullscreen-Ansicht mit Fokus auf Eingabe und Ergebnissen.

## Interaktionen

- Hauptaktionen müssen direkt funktionieren: Seite erstellen, öffnen, umbenennen, duplizieren, verschieben, favorisieren, löschen.
- Kontext- und Template-Aktionen erscheinen als hochwertige Bottom-Sheets.
- Animationen bleiben kurz, weich und funktional.
- Keine Cloud-, Login-, Analytics- oder Firebase-Muster; die V1 ist offline-first.

## Typografie

- Android-Systemschrift/Sans-Serif.
- Grosse Seitentitel mit klarer Gewichtung.
- Kompakte Labels in Navigation, Listen und Bottom-Sheets.
- Keine verspielten Fonts, keine Marketing-Hero-Typografie innerhalb der App-Oberflaeche.

## V1-Grenzen

- Dark Mode ist vorbereitet, aber visuell noch nicht feinjustiert.
- KI ist lokal als ruhige Chat-Erfahrung vorbereitet; echte Modellantworten sind nicht Teil der V1.
- Papierkorb-Status wird gespeichert, Wiederherstellung folgt später.
- Datenbank-Views sind in Phase 2 als Tabelle, Liste und mobiles Kanban-Board umgesetzt.

## Phase 2: Block-Editor und Datenbanken

- Der Editor bleibt blockweise aufgebaut, um Cursor- und Auswahlprobleme zu vermeiden.
- Slash-Menü und Blockaktionen erscheinen ruhig, textorientiert und ohne schwere Toolbar-Optik.
- Datenbankeigenschaften werden als dezente Zeilen und Pills angezeigt, nicht als bunte Chips.
- Tabellen dürfen horizontal scrollen; Kanban-Spalten bleiben auf Mobile breit genug und werden seitlich gescrollt.
- Datenbankeinträge sind normale Seiten mit zusätzlichen Eigenschaften oberhalb der Notizblöcke.
