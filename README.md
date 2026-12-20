# hibiscus-auswertung

Auswertungs-Cockpit als Plugin für [Hibiscus](https://www.willuhn.de/products/hibiscus/) (Jameica).

Ziel: Quicken-ähnliche Auswertungen (Einnahmen/Ausgaben je Monat, Vermögensentwicklung, Kategorien im Vergleich, Monatsübersicht) mit Filtern für Zeitraum, Konten und Kategorien. Hibiscus selbst bleibt unverändert; das Plugin läuft daneben.

## Stand

Version 1.1: **Stand 20.12.2026.** Zusammen mit dem Depot-Plugin und dem Bankimport (beide ebenfalls 1.1) die Version, die alles zusammenfasst, was nach 1.0 mit gleicher Versionsnummer dazukam: im Cockpit der Menüpunkt **Berichte** (Kontoauszug, Kategoriebericht, Steuerbericht, eigene Vorlagen) und der Menüpunkt **Analyse** (die Seite selbst liegt im Depot-Plugin). Die Plugin-Version lautet ab jetzt 1.1.<Laufnummer>; Jameica sieht sie als Update zu 1.0.x. **Das Steuer-Plugin bleibt bei 0.5.** Die folgenden Absätze „Neu in 1.1“ beschreiben die Teile.

Neu in 1.1 (nach dem Setzen von 1.1, gleiche Versionsnummer, höhere Laufnummer): **Berichte: Seitenränder und Heftrand.** Im Bereich „Darstellung“ lassen sich die Ränder für den Druck einstellen: oben, unten, links und rechts in Millimetern (0 bis 50; Voreinstellung 12, unten 16, wie bisher) und ein **Heftrand (Lochrand)** von 0 bis 50 Millimetern mit der Lage „links“ oder „oben“ (bei A4 quer je nach Einheften oft oben). Der Heftrand kommt zum Rand an dieser Seite dazu (zum Beispiel links 12 plus 20 gleich 32 Millimeter). Das gilt für A4 hoch und quer, für den Druck über den Browser und für die HTML-Datei (Regel `@page`); das Blatt auf dem Bildschirm wird entsprechend schmaler, sodass man den Umbruch gleich sieht, und „Breiten automatisch“ rechnet mit der neuen Breite. Die Ränder gehören zum Drucker und nicht zu einem Bericht: Sie gelten für alle Berichte auf diesem Rechner, stehen nicht in den Vorlagen und werden mit den übrigen Einstellungen nur in den Jameica-Einstellungen dieses Rechners gemerkt; „Ränder zurücksetzen“ stellt die Voreinstellung wieder her. Ein Papierwechsel im Druckdialog des Browsers kann die Ränder wieder überschreiben. Zugleich wurde behoben, dass bei A4 quer die Tabelle im Druck um 4 Millimeter breiter sein konnte als der Satzspiegel (die Breite im Druck ist jetzt immer automatisch). Getestet sind Rechnung, Eingaben, Merken (auch unbrauchbare Werte) und die Ränder am echten PDF aus Chrome (gemessen: linker, rechter, oberer und unterer Rand, hoch und quer, mit Heftrand links und oben) mit absichtlich eingebauten Fehlern (alle erkannt). **Nicht geprüft:** der Druck über den Standardbrowser unter Windows und der Ausdruck auf Papier mit der Lochung (ob der Druckertreiber den Rand einhält).

Neu in 1.1 (zuerst nach 1.0 mit gleicher Versionsnummer ausgeliefert): **Berichte.** Im Zweig „myFinance“ steht direkt unter „Cockpit“ der neue Eintrag „Berichte“ (Symbol: Dokumente). Er zeigt ein Berichtsblatt im Stil von Quicken und Lexware Finanzmanager, nur zur privaten Information: Filter vorab (Zeitraum, Konten unabhängig von den Kategorien, Kategorien mit Unterkategorien, Empfänger ausklammern, Text, Art, Umbuchungen), frei wählbare Spalten mit ziehbarer Breite (am Griff rechts im Spaltenkopf; ein Doppelklick auf den Griff passt diese Spalte dem Inhalt an, der Knopf „Breiten automatisch“ alle; Text bricht nur an Leerzeichen, nach Bindestrich und Unterstrich um, ein Wort nur dann, wenn es allein breiter ist als die Spalte), zwei Gruppierungsebenen (Konto, Kategorie, Oberkategorie, Empfänger, Monat, Steuer-Posten) mit Zwischensummen und zuklappbaren Blöcken, Unterkategorien unter einer Oberkategorie eingerückt und nur mit dem Rest des Pfads, Einnahmen grün, Ausgaben rot, die Beträge wahlweise in einer Spalte mit Vorzeichen (Voreinstellung bei Kontoauszug und Monat nach Konten, spart Platz) oder getrennt in Einnahme und Ausgabe, wahlweise Haben/Soll, Salden nur für Anfang und Ende des Zeitraums (als Erstes oben im Blatt, die Zahlen fett; wahlweise unten), der Verwendungszweck wahlweise auf 1 bis 5 Zeilen begrenzt (nur Anzeige und Druck, mit „…“ abgeschnitten; die Daten und die CSV-Datei bleiben unberührt, Voreinstellung ist der volle Text), optional eine Kategorienübersicht auf einer eigenen zweiten Seite, A4 hoch oder quer. Titel, Untertitel, Zeitraum und Datum lassen sich im Blatt überschreiben. Ausgabe: Drucken (Standarddrucker oder PDF-Drucker über den Standardbrowser), HTML speichern, CSV speichern. Ein Doppelklick auf eine Buchung öffnet sie in Hibiscus. Standard-Vorlagen (Kontoauszug, Kategoriebericht, Eine Kategorie über alle Konten, Steuerbericht, Monat nach Konten) sind fest; eigene Berichte lassen sich als „Meine Vorlagen“ speichern, umbenennen und löschen, der Zeitraum einer Vorlage ist fest oder läuft mit (zum Beispiel Vormonat). **Das Cockpit liest nur:** Hibiscus (und für den Steuerbericht die Tabellen des Steuer-Plugins) werden nur gelesen, nichts wird geschrieben. **Speicherung:** Vorlagen und der letzte Zustand liegen ausschließlich in den Jameica-Einstellungen dieses Rechners (wie die Filter des Cockpits), nirgends sonst: nicht im Repository, nicht in der Hibiscus-Datenbank, nicht in der Cloud, kein Abgleich zwischen Installationen. Die Seite lädt nichts aus dem Netz. Im Repository liegen keine Beispieldaten für die Berichte; ohne Daten zeigt die Seite „Keine Daten“. **Reihenfolge beim Aktualisieren:** nur das Cockpit, Depot-Plugin und Bankimport bleiben unberührt. `BerichtJsonTest`, `SteuerPostenTest`, `BerichtDateiTest`, `MenueXmlTest` und `HilfeTest` (jeder Knopf hat eine Hilfezeile) prüfen die Java-Seite.

Neu in 1.1 (zuerst nach 1.0 mit gleicher Versionsnummer ausgeliefert): **Menüpunkt „Analyse“.** Im Zweig „myFinance“ steht unter „Depot und Kontoimporte“ neben „Importe“ der neue Eintrag „Analyse“ (Symbol: Flächendiagramm mit Spitze aus Hibiscus). Er öffnet über `gui/MenueAnalyse.java` die Seite `hibiscus.depot.gui.AnalyseOpen` des Depot-Plugins; fehlt das Plugin oder ist es zu alt, kommt wie bei den anderen Seiten ein Hinweis. Das Cockpit bleibt von Hibiscus allein abhängig. **Reihenfolge beim Aktualisieren:** zuerst das Cockpit, danach das Depot-Plugin mit der Seite. `MenueXmlTest` prüft Reihenfolge, Kennung, Symbol und Zielklasse des neuen Eintrags.

Version 1.0: **Erste Hauptversion.** Inhaltlich gleich 0.13, es kommt nichts Neues; geändert ist nur die Versionsnummer. 1.0 heißt: Cockpit, Depot-Plugin und Bankimport sind in einem echten Jameica durchgesehen, Zahlen und Diagramme stimmen. Die Plugin-Version lautet ab jetzt 1.0.<Laufnummer>; Jameica sieht sie als Update zu 0.13.x. Das Steuer-Plugin bleibt bei 0.x.

Version 0.13: **Kategorien-Filter zum Auf- und Zuklappen.** In der Liste „Kategorien“ hat jede Kategorie mit Unterkategorien einen Pfeil (▸ zu, ▾ auf). Ein Klick auf den Pfeil oder den Namen klappt die Unterkategorien auf oder zu; das Häkchen wählt die Kategorie samt allem darunter an oder ab. Die Knöpfe „Alle aufklappen“ und „Alle zuklappen“ stehen neben „Alle“ und „Keine“. Zu Beginn ist alles zugeklappt und alles angehakt; wie weit aufgeklappt ist, merkt sich die Seite nicht. **Diagramm „Einnahmen und Ausgaben je Monat“:** Ist die Nachbarkarte „Kategorien im Vergleich“ länger, füllt das Diagramm die Höhe der Karte aus (mindestens 290 Pixel), statt eine leere Fläche darunter zu lassen; es folgt der Nachbarkarte beim Umschalten und bei Größenänderung. **Buchungsliste:** Die Spalten „Kategorie“ und „Konto“ brechen nicht mehr mitten im Wort um, sondern nur an Leerzeichen und nach einem Unterstrich. **Umbuchungen:** Das Häkchen „In Auswertungen ignorieren“ (auch auf einer Oberkategorie, es gilt für alles darunter) rechnet das Cockpit jetzt selbst aus (`daten/Ausschluss`, ohne Jameica getestet) und hängt nicht mehr von einer Methode der Hibiscus-Version ab. Unter „Hinweise zu den Daten“ steht, welche Kategorien das Häkchen tragen, oder dass keine es trägt.

Version 0.12: **Doppelklick springt nach Hibiscus.** In jeder Buchungsliste des Cockpits öffnet ein Doppelklick auf eine Zeile den Umsatz in Hibiscus (bei einem Offline-Konto die Bearbeitungsmaske, sonst die Detailansicht), zum Beispiel um die Kategorie zu ändern. Ein Doppelklick auf einen Kontonamen in der Kontenliste oder im Abgleich je Konto öffnet die Umsatzliste des Kontos in Hibiscus; bei Depots und Depot-Cash die Seite des Depot-Plugins. Buchungen des Depot-Cash stehen nicht in Hibiscus; dafür erscheint ein Hinweis. Im Abgleich wartet der einfache Klick einen Augenblick, damit der Doppelklick nicht vorher die Liste öffnet. Das geht nur im Cockpit-Fenster von Jameica, nicht im Standardbrowser. Die Entscheidung, wohin ein Doppelklick führt, steht in `menue/Sprung` (ohne Jameica getestet, `SprungTest`).

Version 0.11: **Menü „myFinance“.** Das Cockpit trägt jetzt den ganzen Menüzweig „myFinance“ (Symbol: geöffnete Geldbörse, startet aufgeklappt) in seiner `plugin.xml`, in fester Reihenfolge: Cockpit, Banken und Depot-Cash, Depot und Kontoimporte (darunter Importe), Steuer. Die Seiten der drei anderen Plugins öffnet das Cockpit über kleine Hinweis-Aktionen (`gui/Menue*.java`, Logik in `menue/Weiterleitung.java`): Fehlt ein Plugin oder ist es zu alt, kommt eine verständliche Meldung statt eines Fehlers im Log. Daten, Seiten und Updates bleiben je Plugin. Das Cockpit hängt weiterhin nur von Hibiscus ab (keine Abhängigkeit zu Depot, Banken und Depot-Cash oder Steuer, auch keine optionale: die Seite wird erst beim Klick über den gemeinsamen Klassenlader von Jameica gesucht; eine Abhängigkeit mit `required="true"` darf es nie geben, sonst startet das Cockpit samt Menü nicht, wenn ein anderes Plugin fehlt oder alt ist). Ohne Cockpit hätten die anderen drei Plugins keinen Menüpunkt. **Reihenfolge beim Aktualisieren:** zuerst das Cockpit (dann steht für kurze Zeit alles doppelt, beide Wege funktionieren), danach Depot (0.40), Banken und Depot-Cash (0.14) und Steuer (0.5), die ihre alten Menüeinträge abgeben. Die neuen Menü-Kennungen beginnen mit `hibiscus.myfinance.navi`.

Behoben (0.11): In der Vermögensentwicklung zählt ein Kreditkarten- oder Darlehenskonto mit **Guthaben** (zum Beispiel eine aufgeladene Karte) jetzt zum Vermögen. Bisher stand es wegen der Kontoart unter „Verbindlichkeiten“ und die Säulen (von null aus gezeichnet) schlossen nicht mit dem Punkt des Nettovermögens ab. Das Nettovermögen selbst bleibt gleich; nur die Aufteilung auf Vermögen und Verbindlichkeiten ändert sich bei solchen Konten.

Geändert (nach 0.10, gleiche Versionsnummer, höhere Laufnummer): Auf der Cockpit-Seite steht die **Vermögensentwicklung** jetzt oben links neben der Kontenliste, **Einnahmen und Ausgaben je Monat** darunter links, daneben „Kategorien im Vergleich“ (Wunsch von Martim, 16.12.2026: die Kontenliste mit den Salden gehört zur Vermögensentwicklung). Nur die Reihenfolge der Karten und die Namen der Rasterklassen in `index.html` ändern sich (`c-main`, `c-side`, `c-half` beschreiben den Platz, nicht die Karte); Zahlen und Rechnung bleiben.

Behoben (nach 0.10, gleiche Versionsnummer, höhere Laufnummer): Das Cockpit fragt die Tabellen des Depot-Plugins (`hibdepot_spiegel`, `hibdepot_stand`, `hibdepot_depot`, `hibdepot_csv_buchung`) nur noch ab, wenn es sie gibt (vorher Nachsehen in `information_schema`). Fehlte eine, etwa weil die Seiten des Depot-Plugins noch nie offen waren, fing das Cockpit den Fehler zwar ab, aber Jameica protokollierte ihn und legte danach beim Beenden keine automatische Sicherung an.

Version 0.10: **Spiegel-Konten werden nicht doppelt gezählt.** Konten in Hibiscus, in die das Depot-Plugin (ab dessen Version 0.39, Reiter „Salden in Hibiscus“) das Cash oder den Depotwert eines Brokers als Saldo schreibt, nimmt das Cockpit nicht als eigene Konten: ihr Saldo ist eine Kopie von Werten, die das Cockpit schon aus den Tabellen des Depot-Plugins liest (Depotreihe und Cash), und stünde sonst doppelt in der Vermögensentwicklung. Ihre eigenen Umsätze zählen im Cockpit dann ebenfalls nicht mehr. Die Zuordnung steht in der Tabelle `hibdepot_spiegel` des Depot-Plugins (nur gelesen); fehlt sie, bleibt alles wie bisher. In den Hinweisen zu den Daten steht, welche Konten nicht mitgezählt sind. **Reihenfolge beim Update:** zuerst Depot 0.39, dann Bankimport 0.11, dann dieses Plugin. Nicht in einem echten Jameica gesehen.

Version 0.9: **Hilfezeilen an allen Schaltern.** Hält man die Maus kurz über einen Schalter, steht dort in ein bis zwei Sätzen, was er tut: der Knopf unter dem Cockpit in Jameica und die gut 20 Schalter auf der Cockpit-Seite selbst (Diagramm/Tabelle, Balken/Kreis, Ausgaben/Einnahmen, Haupt/Unter, die Auswahl der Zu- und Abflüsse, Zurücksetzen, Alle aufklappen, Schließen, Buchungen anzeigen) sowie die Auswahlfelder Zeitraum, Vergleich, Konten und Kategorien. Ein Test sorgt dafür, dass kein neuer Schalter ohne Hilfezeile entsteht. Sonst ändert sich nichts.

Version 0.8: Die Karte "Zu- und Abflüsse" gilt jetzt für alle Konten, mit Netto-Linie und einem Abgleich je Konto gegen den Saldo (siehe "Neu in 0.8"). Version 0.7: Das Cash-Konto von Trade Republic und Bitpanda hat Einzelbuchungen aus den CSV-Zeilen (siehe "Neu in 0.7"). Version 0.6: Das Cash der Depots heißt jetzt "<Depot> Cash" in der Gruppe "Depot-Cash" (siehe "Neu in 0.6"). Version 0.5: Das Bargeld der Depots steht als eigenes Konto je Depot im Cockpit (siehe "Neu in 0.5"). Version 0.4: Das Cockpit liest **echte Daten aus der Hibiscus-Datenbank** (nur lesend, es wird nichts verändert). Neu in 0.4: Die Depotstände des Schwester-Plugins Hibiscus-Depot erscheinen in der Vermögensentwicklung und in der Kontoauswahl (siehe unten). Neu in 0.3: Kategorien in beliebiger Tiefe, Kreisdiagramm, Drilldown-Fenster, gemerkte Filter und ein Icon im Navigationsbaum. Die Daten bleiben auf dem eigenen Rechner; die erzeugte Seite liegt im Arbeitsordner des Plugins (`cockpit/cockpit.html`) und wird bei jedem Öffnen neu geschrieben.

Regeln bei der Datenübernahme:

- **Konten:** alle Konten außer Wertpapier- und Fondsdepots von Hibiscus (die haben keine Umsätze). Deaktivierte Konten (und deaktivierte Depotkonten) sind ausgeblendet, wie in Hibiscus selbst; ihre Daten bleiben erhalten und erscheinen wieder, wenn das Konto reaktiviert wird.
- **Depots:** siehe Abschnitt "Neu in 0.4".
- **Kategorien:** wie in Hibiscus, also feste Zuordnung oder Suchmuster. Die Hierarchie (Oberkategorie und Unterkategorien) bleibt erhalten. Kategorien vom Typ "egal" erben Einnahme oder Ausgabe von der Oberkategorie, oberste "egal"-Kategorien richten sich nach ihrer Nettosumme.
- **Umbuchungen:** Kategorien, die in Hibiscus mit "In Auswertungen ignorieren" markiert sind (auch über eine Oberkategorie), zählen nicht als Einnahme oder Ausgabe.
- **Ohne Kategorie:** erscheinen unter "Nicht zugeordnet (Einnahmen)" und "Nicht zugeordnet (Ausgaben)".
- **Depot-Viewer:** Umsätze mit dem Kommentar "Automatisch erzeugt von DepotViewer" werden ignoriert, damit nichts doppelt gezählt wird.
- **Salden:** vom aktuellen Kontosaldo rückwärts aus den Umsätzen berechnet (Monatsenden plus aktueller Stand).
- Unten auf der Seite steht eine Liste "Hinweise zu den Daten" mit Zahlen zu diesen Punkten.
- Das Lesen läuft im Hintergrund; bei Fehlern erscheint ein Hinweis und die Seite zeigt erfundene Demo-Daten.

Anpassung an die Fensterbreite (Patch zu 0.4):

- **Raster:** Bei schmalen Fenstern stehen die Karten untereinander, bei mittleren sind die Konten breiter (5 von 12 Spalten), erst ab etwa 1400 Pixel Breite wie bisher (8 zu 4). Gemessen wird die Breite des Anzeigebereichs, nicht die Bildschirmauflösung. Windows-Skalierung (125 %, 150 %) macht den Bereich in der Seite entsprechend kleiner.
- **Lange Namen:** Konto-, Kategorie- und Buchungsnamen brechen um statt die Tabelle nach rechts zu schieben. In der Monatsübersicht bleibt die Namensspalte stehen, die Monate scrollen daneben (bei sehr schmalen Fenstern unvermeidlich); gekürzte Namen zeigt der Mauszeiger.
- **Schmale Karten:** Die Tabelle "Kategorien im Vergleich" blendet bei wenig Platz zuerst "Vergleich" und "Abw. %", dann "Differenz" aus. Das Drilldown-Fenster zeigt weiterhin alle Spalten.
- **Buchungsliste:** Breiter auf großen Fenstern (bis 820 Pixel). Bei schmalen Fenstern stehen Kategorie und Konto als kleine Zeile unter dem Empfänger.
- Technik: Die Karten messen ihre eigene Breite (CSS Container Queries). Ein sehr alter eingebetteter Browser ohne diese Funktion zeigt alle Spalten und scrollt wie vorher.

### Beginn eines Kontos (Patch zu 0.4)

Ein Konto zählt in der Vermögensentwicklung erst ab seinem ersten Umsatz. Davor wird es nicht mehr mit dem Anfangssaldo zurückgeschrieben, sodass z. B. ein Darlehen, das erst später abgeschlossen wurde, nicht schon Jahre früher als Verbindlichkeit erscheint.

- In der Karte "Konten" steht unter jedem Namen, ab wann das Konto zählt. Über "ändern" lässt sich ein eigenes Datum setzen, "Von Anfang an" rechnet das Konto über den ganzen Zeitraum, "Automatisch" geht zurück zum ersten Umsatz.
- Konten ganz ohne Umsätze gelten für den ganzen Zeitraum (ihr aktueller Saldo ist alles, was bekannt ist). Sie stehen in den Hinweisen unten, damit man ihren Beginn bei Bedarf einstellen kann.
- Die Einstellung wird wie die Filter gemerkt. Depots haben ihre eigenen Stände und brauchen keinen Beginn.

Neu in 0.8:

- **Karte "Zu- und Abflüsse" für alle Konten** (vorher "Depot-Cash: Zu- und Abflüsse", nur für das Cash von Trade Republic und Bitpanda). Sie zeigt je Monat, was auf die gewählten Konten kommt (Zuflüsse) und was abgeht (Abflüsse), samt einer **Netto-Linie**. Umschalter: *Alle Buchungen* (auch Umbuchungen, Einnahmen und Ausgaben; Zuflüsse minus Abflüsse ist die Änderung des Saldos), *Ein- und Auszahlungen* (nur Umbuchungen: bei normalen Konten die Kategorien mit "von Auswertungen ausschließen", beim Depot-Cash die Ein- und Auszahlungen) und *Käufe und Verkäufe* (nur Depot-Cash). Zeitraum und Konten wirken wie in den anderen Karten, die Kategorien nicht. Ein Klick auf einen Balken zeigt die Einzelbuchungen. Die Karte ist immer da, sobald es Buchungen gibt.
- **Abgleich je Konto** unter dem Diagramm: Saldo am Anfang des Zeitraums, Zuflüsse, Abflüsse, Saldo am Ende und die **Differenz**, die 0,00 sein soll. Bei Konten mit Umsätzen ist der Saldo aus dem aktuellen Kontostand und den Buchungen gerechnet; beim Depot-Cash stammt er aus den gespeicherten Ständen, die Differenz zeigt also, wo diese von den Buchungen der CSV abweichen (zum Beispiel bei einem Export ohne Kontoeröffnung). Ein Klick auf eine Zeile zeigt alle Buchungen des Kontos im Zeitraum. Konten ohne Einzelbuchungen (zum Beispiel das Cash bei Interactive Brokers) zeigen nur die Salden. Depots mit Papieren haben keine Buchungen und fehlen.
- **Umbuchungen mit Kategorie:** In der Buchungsliste steht bei Umbuchungen jetzt der Name der Kategorie, die sie von den Auswertungen ausschließt (statt nur "Umbuchung").
- **Cash als Stufen:** Das Cash von Trade Republic und Bitpanda gilt zwischen zwei Buchungstagen unverändert und springt am Buchungstag. Vorher wurde zwischen zwei gespeicherten Ständen linear gezeichnet, dadurch stimmten Monatsenden und der Anfangssaldo eines Zeitraums nicht, wenn zwischen den Buchungen Tage lagen. Depots mit Papieren und Cash ohne Buchungen bleiben bei der linearen Verbindung.

Neu in 0.7:

- **Einzelbuchungen auf dem Cash-Konto:** Das Konto "Trade Republic Cash" und das Konto "Bitpanda Cash" haben jetzt Buchungen. Sie kommen aus den Zeilen des CSV-Exports, die das Depot-Plugin ab Version 0.19 speichert (nur lesend). Zu Interactive Brokers gibt es keine Einzelbuchungen (der Bericht liefert nur den Tageswert); dort bleibt es beim Verlauf.
- **Einordnung:** Einzahlung und Auszahlung sowie Kauf und Verkauf sind **Umbuchungen** (weder Einnahme noch Ausgabe; die Einzahlung steht auf dem Girokonto schon). Dividende, Zinsen und Prämie sind **Einnahmen**, Gebühr und Steuer (auch der Steuerausgleich) **Ausgaben**, jeweils in eigenen Kategorien "Depot-Cash: Dividenden", "… Zinsen", "… Prämien", "… Gebühren", "… Steuern". Gebühr und Steuer einer Zeile stehen als eigene Buchung daneben. Jede andere Zeilenart mit einem Betrag (zum Beispiel Kartenzahlung) steht unter "Nicht zugeordnet", nichts wird geraten; die Hinweise unten nennen die Arten. Zeilen ohne Geldwirkung (Einlieferung, Belohnung in Kryptowerten) ergeben keine Buchung. Die Summe aller Buchungen eines Kontos ist das Cash laut CSV.
- **Neue Karte "Depot-Cash: Zu- und Abflüsse":** Balken je Monat für Einzahlungen und Auszahlungen (umschaltbar auf Käufe und Verkäufe) mit Tabelle; ein Klick auf einen Balken zeigt die einzelnen Buchungen. Die Karte erscheint nur, wenn es solche Buchungen gibt, und richtet sich nach Zeitraum und Konten oben, nicht nach den Kategorien.
- **Wirkung auf Einnahmen und Ausgaben:** Dividenden, Zinsen und Prämien des Cash erhöhen die Einnahmen, Gebühren und Steuern die Ausgaben, solange das Cash-Konto in der Kontoauswahl angehakt ist. Die Salden (Vermögensentwicklung) bleiben die gespeicherten Stände des Depot-Plugins.
- **Voraussetzung:** Hibiscus-Depot ab Version 0.19 (die Tabelle der CSV-Zeilen); bei einer älteren Version bleibt das Cash-Konto ohne Buchungen. Das Cash stimmt nur, wenn der CSV-Export mit der Kontoeröffnung beginnt (dort fehlt sonst der Anfangsbestand).

Neu in 0.6:

- **Neue Namen:** Das Konto mit dem Cash eines Depots heißt jetzt "Trade Republic Cash", "Bitpanda Cash", "Interactive Brokers Cash" (vorher "… Bargeld"), die Gruppe in der Kontoauswahl "Depot-Cash" (vorher "Depot-Bargeld"). Sonst ändert sich nichts; die Werte sind dieselben. Passend zum Depot-Plugin ab 0.26, das im Depot-Modul eigene Ansichten "Cash aller Depots" und "<Depot> Cash" hat.
- Die Einstellungen der Kontoauswahl bleiben erhalten (sie hängen an der Kontonummer, nicht am Namen).

Neu in 0.5:

- **Depot-Bargeld als eigenes Konto:** Hat ein Depot Bargeld (Verrechnungskonto bei Trade Republic, Guthaben bei Bitpanda, Bargeld und Abgrenzungen bei Interactive Brokers), steht es im Cockpit getrennt: das Depot (z. B. "Trade Republic") enthält nur die Papiere, daneben gibt es das Konto "Trade Republic Bargeld" in der Gruppe "Depot-Bargeld". Beide lassen sich in der Kontoauswahl einzeln ein- und ausschalten; neu angelegte stehen zunächst auf "an", damit das Vermögen wie bisher vollständig ist.
- **Summe bleibt gleich:** Depot und Bargeld ergeben an jedem Tag zusammen die gespeicherte Depotsumme, also dasselbe Vermögen wie vor 0.5; es ist nur aufgeteilt.
- **Voraussetzung:** Hibiscus-Depot ab Version 0.25 (speichert je Stand, wie viel davon Bargeld ist; ältere Stände füllt das Plugin beim Start nach). Bei einer älteren Version oder bei Ständen ohne Angabe (von Hand eingetragen, Bericht nur mit Summe) gibt es kein getrenntes Bargeld, die ganze Summe zählt zum Depot, und ein Hinweis nennt die Zahl.
- Zwischen zwei Ständen wird das Bargeld wie das Depot linear interpoliert.

Neu in 0.4:

- **Depots in der Vermögensentwicklung:** Das Cockpit liest die gespeicherten Depotstände des Plugins Hibiscus-Depot (Tabellen `hibdepot_stand` und `hibdepot_depot` in derselben Hibiscus-Datenbank, nur lesend) und zeigt jedes Depot als eigenes Konto der Gruppe "Depots". Damit steht der Depotwert in der Vermögensentwicklung (Monatsenden und frei gewählte Zeiträume), in der Konten-Tabelle und in der Kontoauswahl, wo sich jedes Depot einzeln ein- und ausschalten lässt.
- **Alle Stände zählen:** Jeder gespeicherte Stand geht ein, egal wann er abgerufen oder von Hand eingetragen wurde. Zwischen zwei Ständen wird **linear nach Tagen interpoliert**. Nach dem letzten Stand gilt dessen Wert unverändert bis heute. Vor dem ersten Stand ist nichts bekannt und es wird nichts zurückgerechnet: Das Depot zählt erst ab seinem ersten Stand, das Vermögen springt dort.
- **Keine Buchungen:** Depots (die Papiere) haben hier nur Salden. Einnahmen, Ausgaben und Kategorien bleiben unberührt, es wird nichts doppelt gezählt. Das Cash-Konto hat ab 0.7 Buchungen (siehe "Neu in 0.7").
- **Hinweise:** Unter "Hinweise zu den Daten" steht je Depot, wie viele Stände es gibt, ab wann, wie viele Tage interpoliert wurden und wie alt der letzte Stand ist (Warnung ab 7 Tagen). Stände in anderer Währung als Euro bleiben draußen (nicht umgerechnet). Ist das Depot-Plugin nicht installiert oder leer, arbeitet das Cockpit wie vorher.
- Die Berechnung (`DepotReihe`) und das Einlesen (`DepotLeser`) sind ohne laufendes Jameica getestet, mit erfundenen Daten: `tools/run-tests.sh`.

Neu in 0.3:

- **Beliebige Kategorietiefe:** Unterkategorien der 3., 4. und weiterer Ebenen erscheinen im Filter, in "Kategorien im Vergleich" (Haupt = oberste Ebene, Unter = einzelne Kategorie mit Pfad) und in der Monatsübersicht (aufklappbarer Baum). Beträge, die direkt auf einer Oberkategorie gebucht sind, stehen als "direkt gebucht" daneben und gehen nicht mehr verloren.
- **Kreisdiagramm:** "Kategorien im Vergleich" lässt sich zwischen Balken und Kreis umschalten. Die größten 8 Kategorien bekommen eine eigene Farbe, der Rest steht gesammelt unter "Übrige".
- **Drilldown:** Ein Klick auf eine Kategorie mit Unterkategorien öffnet ein Fenster (Overlay in der Seite) mit deren Aufschlüsselung als Balken oder Kreis. Weiter klicken geht eine Ebene tiefer, oben zeigt ein Pfad (Brotkrumen) den Weg zurück. Blätter öffnen die Buchungsliste.
- **Filter merken:** Zeitraum, Vergleich, Konten, Kategorien, Haupt/Unter, Ausgaben/Einnahmen, Ansichten, Sortierung und aufgeklappte Zweige werden in den Jameica-Einstellungen des Plugins gespeichert und beim nächsten Öffnen wiederhergestellt. Neue Konten und Kategorien sind automatisch eingeschaltet.
- **Icon** im Navigationsbaum (Ring- und Balkendiagramm), in vier Größen für hochauflösende Bildschirme.

Weiteres:

- Die Seite wird im eingebetteten Browser von Jameica gezeigt (unter Windows bestätigt). Steht dieser nicht zur Verfügung, erscheint ein Hinweis mit einem Knopf, der die Seite im Standardbrowser öffnet.
- Getestet mit erfundenen Daten (mehrere Konten, Kategorien, Umbuchungen, Fremdwährung, Depotkonto, Depotstände mit Interpolation).

## Geplant

1. Feinschliff nach ersten Läufen mit den echten Daten (Umbuchungen, Zuordnung, Salden prüfen).
2. Depot-Positionen und Tageskurse bleiben im Schwester-Plugin hibiscus-depot. Das Cockpit nimmt von dort nur die Depotsummen.

## Installation

**Einmal von Hand** (ZIP aus dem Repository herunterladen):
`https://toast-kuchen.github.io/hibiscus-auswertung/hibiscus.auswertung/hibiscus.auswertung.zip`
In Jameica im Plugin-Fenster "Plugin manuell installieren…", danach Jameica neu starten.

**Über das Repository** (empfohlen, ermöglicht Updates):
Im Plugin-Fenster "Repositories bearbeiten…" → "Neues Repository hinzufügen…" und eintragen:

```
https://toast-kuchen.github.io/hibiscus-auswertung
```

Danach erscheint das Plugin unter "Verfügbare Plugins". Dasselbe Repository enthält auch die Schwester-Plugins **Hibiscus-Depot**, **Hibiscus-Steuer** und **Hibiscus-Bankimport** (Einträge in `tools/weitere-plugins.txt`; gebaut und veröffentlicht werden sie weiter aus den Repositories hibiscus-depot, hibiscus-steuer und hibiscus-bankimport). Wer alle will, braucht nur diese eine Adresse.

## Updates

Jede Änderung auf `main` baut automatisch eine neue Version (`0.1.<laufende Nummer>`) und veröffentlicht sie über GitHub Pages. Jameica findet sie über den Reiter "Updates" (oder von selbst, wenn die automatische Suche eingeschaltet ist). Aktiv wird ein Update erst nach einem Neustart von Jameica.

Neuere Jameica-Versionen installieren **unsignierte** Plugins nicht mehr ohne Rückfrage. Es gibt zwei Betriebsarten:

- **Mit einem Klick:** Jameica meldet das Update, du installierst es im Reiter "Updates" und bestätigst die Rückfrage zum fehlenden Herausgeber-Zertifikat.
- **Vollautomatisch:** Das Plugin wird signiert (siehe unten). Dann installiert Jameica Updates ohne Rückfrage, wenn "Automatisch herunterladen und installieren" eingestellt ist.

### Signieren einrichten (optional, einmalig)

Die Signatur schützt die Updates davor, dass jemand die Datei oder die GitHub-Seite austauscht: Jameica nimmt nur Dateien an, die mit dem privaten Schlüssel des Herausgebers signiert sind. Ein Schlüsselpaar gilt für dieses Plugin **und** für hibiscus-depot. Ausführliche Anleitung: [SIGNIEREN.md im Repository hibiscus-depot](https://github.com/Toast-Kuchen/hibiscus-depot/blob/main/docs/SIGNIEREN.md).

1. `tools/create-signing-key.sh` ausführen (benötigt `openssl`, unter Windows in "Git Bash"). Es erzeugt `signing/private.key` (geheim, steht in `.gitignore`) und `signing/certificate.pem`.
2. `signing/certificate.pem` ins Repository einchecken.
3. Den Inhalt von `signing/private.key` in den Repo-Einstellungen unter *Secrets and variables → Actions* als Secret `PLUGIN_SIGNING_KEY` hinterlegen (auch im Repository hibiscus-depot).
4. Beim ersten Vertrauen fragt Jameica, ob dem Zertifikat vertraut wird. Den angezeigten Fingerabdruck mit der Ausgabe des Skripts vergleichen.

## Entwicklung

`tools/build-plugin.sh` baut Plugin und Repository nach `build/site`. `tools/run-tests.sh` führt die Tests aus (benötigt nur `JAMEICA_SRC`, wegen der H2-Datenbank im Test). Benötigt Java 17 und die Quellcode-Ordner von [jameica](https://github.com/willuhn/jameica) und [hibiscus](https://github.com/willuhn/hibiscus) (`JAMEICA_SRC`, `HIBISCUS_SRC`). Die GitHub-Aktion `.github/workflows/release.yml` macht dasselbe bei jedem Push. Einmalig nötig: Repo-Einstellungen → Pages → Source: **GitHub Actions**.

Aufbau:

- `plugin/plugin.xml` Plugin-Beschreibung (Navigationseintrag, Abhängigkeiten)
- `plugin/src/` Java-Code (nur ASCII, Umlaute als `\uXXXX`)
- `test/` Tests mit erfundenen Daten
- `plugin/resources/cockpit/` Auswertungsseite und Demo-Daten
- `plugin/resources/berichte/` Berichtsseite (ohne Daten; die Daten fügt `gui/BerichtePage.java` beim Öffnen ein)
- `plugin/resources/img/` Navigations-Icon (16/24/32/48 px, Skript: `tools/icons-zeichnen.py`)
- `tools/` Build- und Hilfsskripte

## Hinweise

- Das Repository enthält nur Code und erfundene Demo-Daten, keine echten Konto- oder Depotdaten.
- Hibiscus und Jameica stammen von Olaf Willuhn und stehen unter eigenen Lizenzen. Die Lizenz dieses Plugins ist vorläufig als "GPL v2" in `plugin.xml` eingetragen und noch nicht endgültig festgelegt.
