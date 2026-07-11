# Interactive Template Redesign - Phase 2

Stand: 2026-07-11

Diese Phase betrifft ausschliesslich **Projektuebersicht**, **Lernplan** und **Trainingslog**.
Schnelle Notiz, Wochenplanung und Aufgaben-Datenbank behalten ihre bestehenden spezialisierten
Oberflaechen. Alle neuen Interaktionen schreiben weiterhin in normale lokale Seiten- und
Blockdaten; es wurde kein paralleles Template-Datenmodell eingefuehrt.

## Projektuebersicht: mobiler Projektraum

Der Projektkopf verbindet Zielbild, echten Todo-Fortschritt, Status und den naechsten konkreten
Schritt. Der Status ist als kompakte Auswahl aus In Planung, Aktiv, Wartet und Abgeschlossen
direkt aenderbar. Darunter besitzen Aufgaben, Meilensteine, Blocker, Entscheidungen und Notizen
eigene einklappbare Bereiche mit passender Schnell-Erfassung.

Der Fortschritt wird ausschliesslich aus den vorhandenen Aufgaben- und Meilenstein-Todos
berechnet. Entscheidungen und Blocker bleiben bewusst eigene Protokollbereiche, damit das
Template nicht zu einer groesseren Aufgabenliste wird.

## Lernplan: aktiver Lernarbeitsbereich

Das Lernziel und der reale Lernstand stehen gemeinsam im Fokus. Der naechste Sitzungsfokus sowie
Pruefung oder Zieltermin sind direkt darunter erreichbar. Themen und Lerneinheiten,
Wiederholungen, offene Fragen, Material und Lernnotizen sind getrennte, einklappbare Bereiche.

Lernfortschritt entsteht nur durch abgeschlossene Lerneinheiten und Wiederholungen. Neue Eintraege
erhalten je nach Lernbereich automatisch den sinnvollen Blocktyp: Todo fuer Einheiten und
Wiederholungen, Listenpunkt fuer Fragen und Material, Absatz fuer Notizen.

## Trainingslog: schnelle Einheitenerfassung

Der Trainingskopf trennt Auswahl- und Zahlenwerte klar von freien Notizen. Trainingstyp und
subjektive Belastung werden ueber kompakte Auswahlchips gespeichert; Datum, Dauer und Distanz
sind direkte Eingabefelder, wobei Zahlenfelder eine passende Tastatur anfordern. Die Anzeige der
ausgefuellten Angaben basiert ausschliesslich auf den tatsaechlich gespeicherten Feldern.

Gefuehl, positive Beobachtungen, Beschwerden und die naechste Einheit liegen in eigenen ruhigen
Nachbereitungsbereichen. Das Gefuehl kann schnell eingeordnet und danach weiterhin frei editiert
werden. Es gibt bewusst keine erfundenen Trends oder Verlaufsdiagramme.

## Technische Erweiterungen

- Eindeutige Icon-Keys (`projectspace`, `learningplan`, `traininglog`) aktivieren die jeweiligen
  Editor-Layouts ohne Room-Migration.
- Die Blocklisten werden linear in einen kleinen Kopfbereich und stabile Sektionen zerlegt.
- Fortschrittswerte werden aus dem bereits gelieferten UI-State berechnet; es entstehen keine
  zusaetzlichen Datenbankabfragen oder vollstaendigen Reloads.
- Neue Sektionseintraege verwenden den bestehenden `addBlockAfter`-Pfad. Bearbeiten, Abhaken,
  Verschieben, Loeschen, Suche, Duplizieren und Wiederherstellen bleiben dadurch Bestandteil der
  vorhandenen Workspace-Architektur.
- Einklappzustand ist lokaler UI-State. Bei reduzierten Animationen wird ohne Uebergang gewechselt;
  sonst wird nur der kleine Sektionsinhalt kurz ueberblendet.
- Lange Inhalte bleiben Teil der einzigen aeusseren `LazyColumn`; es wurden keine verschachtelten
  vertikalen Scrollcontainer, Blur-Effekte oder Frame-basierten Datenoperationen eingefuehrt.

## Getestete Ablaeufe

- Kotlin-/Compose-Kompilierung der neuen Editor- und Template-Pfade erfolgreich.
- Debug-Build auf einem Pixel 10 Pro installiert; Projektuebersicht, Lernplan und Trainingslog aus
  dem Template-Browser neu erzeugt und als spezialisierte Editor-Layouts geprueft.
- Lernfokus und erledigte Lerneinheit blieben nach Prozessneustart erhalten; der reale Fortschritt
  aktualisierte sich korrekt und der Inhalt wurde ueber die globale Suche gefunden.
- Trainingstyp, Belastung, Dauer und Gefuehl blieben nach Prozessneustart erhalten; Einklappen und
  erneutes Oeffnen eines Nachbereitungsbereichs funktionierten.
- Recents, Editor-Aktionsmenue und lokale Speicheranzeige wurden auf den neuen Seiten geprueft.

## Verbleibende Einschraenkungen

- Bestehende, vor dieser Phase erzeugte Seiten besitzen noch ihre alten generischen Icon-Keys und
  werden nicht automatisch migriert. Neu aus den drei Templates erzeugte Seiten verwenden die
  spezialisierten Oberflaechen.
- Der Ein-/Ausklappzustand der Bereiche wird nicht dauerhaft gespeichert; alle Inhalte und Werte
  selbst bleiben vollstaendig persistent.
- Das Trainingslog zeigt bewusst keinen Verlauf mehrerer Einheiten, solange dafuer keine echte,
  eindeutig verknuepfte lokale Datengrundlage vorhanden ist.
