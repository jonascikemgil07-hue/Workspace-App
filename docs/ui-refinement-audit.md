# UI Refinement Audit

Stand: 2026-06-21

## Behobene visuelle Fehler

- Die globale UI-Dichte wurde reduziert: Seitentitel, Abschnittstitel, Body-Text, Listenzeilen, Cards, Pills und Icon-Buttons verwenden jetzt kompaktere zentrale Werte.
- Dashboard-Cards wurden flacher und dichter gestaltet, damit auf einem Pixel-9-Screen mehr Inhalt sichtbar bleibt, ohne die ruhige Workspace-Optik zu verlieren.
- Die "Kuerzlich verwendet"-Cards verwenden stabile LazyRow-Items, kleinere feste Layoutbereiche und saubere Ellipsis fuer lange Titel. Titel und Icons werden nicht mehr am Card-Rand abgeschnitten.
- Die private Seitenstruktur wurde verdichtet: geringere Zeilenhoehe, platzsparendere Einrueckung, kleinere Aktionsbuttons und bessere Textbreite.
- Editor-Bloecke, Property-Zeilen, Chips und die untere Editorleiste wurden optisch kleiner und gleichmaessiger gesetzt.
- Bottom-Sheet-Aktionszeilen wurden kompakter und ruhiger gestaltet, damit die Aktionen nicht mehr uebergross wirken.

## Groessen und Tokens

- Neue bzw. genutzte zentrale Werte liegen in `WorkspaceDimens`:
  - `compactSpacing`
  - `standardSpacing`
  - `sectionSpacing`
  - `pageHorizontalPadding`
  - `compactRowHeight`
  - `compactCardPadding`
  - `compactIconButtonSize`
  - `topBarHeight`
  - `editorBottomBarHeight`
  - `dashboardBottomOverlayHeight`
- Die zentrale Compose-Typografie wurde reduziert:
  - `displayLarge`: 30sp / 36sp
  - `headlineLarge`: 23sp / 29sp
  - `titleLarge`: 17sp / 22sp
  - `bodyLarge`: 14sp / 21sp

## Safe-Area- und Clipping-Korrekturen

- Die Editor-Topbar verwendet eine kleinere, konsistente Hoehe und sitzt sauber unter der Statusleiste.
- Seitentitel im Editor starten nicht mehr hinter Status- oder Topbar-Bereichen.
- Mehrzeilige bzw. lange Titel werden mit dynamischer Hoehe statt abschneidenden festen Bereichen gerendert.
- Der Prototyp ist fuer diese mobile Phase auf Hochformat fixiert, damit die Pixel-9-Zielansicht stabil bleibt und keine tabletartige Querformat-Komposition entsteht.

## Dashboard-Overlay

- Die Schnellleiste im Dashboard und in der Workspace-Startansicht bleibt bewusst schwebend ueber dem Content.
- Statt grossem dauerhaftem Bottom-Padding nutzt die Ansicht einen warmen Off-White-Fade mit Transparenz ueber ca. 140dp.
- Der Content darf unter die Leiste laufen und verschwindet dort weich, ohne harten Schnitt oder starke Glasoptik.
- Fuer Performance und Stabilitaet wurde kein Blur eingesetzt, sondern ein einfacher Compose-Gradient.

## Performance-Massnahmen

- "Kuerzlich verwendet" nutzt `LazyRow` mit stabilen Keys.
- Workspace-Baum und Dashboard-Listen bleiben LazyColumn-basiert und vermeiden unnoetig hohe oder starre Child-Layouts.
- Die Verfeinerungen wurden ueber zentrale Designwerte umgesetzt, damit keine verstreuten Einzelwerte neue Layout-Spruenge erzeugen.
- Der Dashboard-Fade ist ein statischer Brush und verursacht keine laufende Animation oder teure Render-Schleife.

## Getestete Screens

- Debug-Build erfolgreich ausgefuehrt.
- App auf angeschlossenem Pixel 9 installiert und gestartet.
- Dashboard im Hochformat kontrolliert.
- Dashboard nach unten gescrollt und Overlay/Fade kontrolliert.
- Workspace-Seitenstruktur und "Kuerzlich verwendet"-Cards kontrolliert.
- Editor mit Datenbankeintrag und laengerem Titel geoeffnet und auf Top-Clipping, Property-Dichte und Block-Dichte geprueft.

## Bekannte Einschraenkungen

- Es wurde kein automatisierter Screenshot-Regressionstest ergaenzt; die Pruefung erfolgte visuell auf dem angeschlossenen Pixel 9.
- Der Android-Emulator konnte in dieser Umgebung nicht verwendet werden, weil die lokale Hypervisor-Beschleunigung fehlt. Stattdessen wurde ein echtes angeschlossenes Pixel-9-Geraet genutzt.
- Die untere Dashboard-Leiste ueberlagert weiterhin bewusst Inhalte. Der Fade reduziert die visuelle Haerte, ersetzt aber keine vollstaendige Kollisionslogik fuer jedes moegliche Datenset.
- Querformat ist fuer diesen mobilen Prototyp bewusst deaktiviert; ein spaeterer Tablet-/Landscape-Pass sollte eigene Layouts erhalten.

## Nachtrag: Editor, Sheets, Templates und KI

Stand: 2026-06-21, zweiter UI-Refinement-Pass

### Editor-Verbesserungen

- Datenbank-Properties wurden kompakter gesetzt: kleinere vertikale Abstaende, schmalere Label-Spalte und rechts scrollbare Status-/Prioritaets-Pills.
- Status- und Prioritaetswerte laufen nicht mehr als halb sichtbare Chips aus dem Screen, sondern bleiben in einer eigenen horizontal scrollbaren Wertespalte.
- Blockzeilen wurden dichter gestaltet: kleinere Prefix-Icons, geringere vertikale Innenabstaende und kompaktere More-Buttons.
- Quote-, Toggle-, Todo-, Image-, Divider- und gerahmte Bloecke wurden visuell besser auf dieselbe Grundlinie gebracht.
- Die untere Editor-Blockleiste wurde reduziert und nutzt weniger vertikalen Raum, bleibt aber oberhalb von Navigation Bar und IME.

### Bottom-Sheets und Vorlagen

- Globale Sheet-Aktionszeilen sind niedriger, Icons sind kleiner und die Trennlinien wirken dezenter.
- Editor-Page-Actions, Block-Actions, Block-Type-Auswahl, Move-Sheet und KI-Vorschau-Sheet sind scrollbar, damit kleine Hoehen keine Inhalte abschneiden.
- Die Template-Auswahl wurde von einer statischen Column auf eine LazyColumn mit stabilen Keys umgestellt.
- Template-Karten wurden kompakter: kleinere Suchleiste, kleinere Icon-Flaechen, kuerzere Innenabstaende, maxLines und Ellipsis fuer lange Texte.
- Das Template-Sheet beruecksichtigt Statusbar-Inset, damit der Titel bei voller Sheet-Hoehe nicht unter der Systemleiste liegt.

### KI und Keyboard

- Die KI-Ansicht nutzt nun einen vertikalen Aufbau statt uebereinandergelegter Bottom-Elemente: Inhalt, Fehlerhinweis und Composer stehen sauber untereinander.
- Der Composer ist niedriger und ruhiger, die Buttons sind kleiner und bleiben gut antippbar.
- Der Composer verwendet `navigationBarsPadding` und `imePadding`, sodass er bei geoeffneter Tastatur ueber dem Keyboard bleibt.
- Der KI-Empty-State ist scrollfaehig und hat zusaetzlichen oberen Abstand, damit er bei kleiner Hoehe nicht mit Statusleiste oder Composer kollidiert.
- Das KI-Eingabefeld hat eine groessere Fokusflaeche und fordert die Softwaretastatur explizit an.

### Getestete Screens

- Debug-Build vor und nach den Aenderungen erfolgreich ausgefuehrt.
- App auf angeschlossenem Pixel 9 installiert und neu gestartet.
- Editor mit langem Titel und Datenbank-Properties geoeffnet.
- Page-Actions-Bottom-Sheet geoeffnet und visuell geprueft.
- Template-Sheet geoeffnet, Safe-Area und mehrere Templates geprueft.
- KI ohne API-Key geoeffnet.
- KI-Eingabe fokussiert und Keyboard-Verhalten mit sichtbarer Tastatur geprueft.

### Verbleibende Einschraenkungen

- Der lokale AVD `Pixel_9` ist vorhanden, startete in dieser Umgebung aber nicht als verfuegbares adb-Geraet. Die visuelle Laufpruefung erfolgte deshalb auf dem angeschlossenen echten Pixel 9.
- Die KI-Empty-State-Position ist bewusst konservativ mit statischem Zusatzabstand geloest. Eine spaetere Version kann den Abstand dynamisch aus der IME-Hoehe ableiten.
- Template-Suche ist weiterhin visuell vorbereitet; die vorhandene Template-Auswahl erzeugt echte Seiten, aber das Suchfeld filtert noch nicht.
