#!/usr/bin/env bash
# Fuehrt die Tests aus, die ohne laufendes Jameica auskommen (Berechnung der Depotreihe, Einlesen aus einer
# Test-Datenbank; alles mit erfundenen Daten).
#
# Benoetigt:
#   JAMEICA_SRC   Ordner mit dem Quellcode von https://github.com/willuhn/jameica (fuer die H2-Datenbank im Test)
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
: "${JAMEICA_SRC:?JAMEICA_SRC fehlt}"

H2="$(find "$JAMEICA_SRC/lib" -name 'h2-*.jar' | head -n 1)"
[ -n "$H2" ] || { echo "h2-*.jar nicht gefunden"; exit 1; }

OUT="$ROOT/build/test-classes"
rm -rf "$OUT"; mkdir -p "$OUT"

javac -nowarn -encoding ISO-8859-1 --release 11 -cp "$H2" -d "$OUT" \
  "$ROOT/plugin/src/hibiscus/auswertung/daten/DepotReihe.java" \
  "$ROOT/plugin/src/hibiscus/auswertung/daten/DepotLeser.java" \
  "$ROOT/plugin/src/hibiscus/auswertung/daten/CashBuchungen.java" \
  "$ROOT/plugin/src/hibiscus/auswertung/daten/SpiegelKonten.java" \
  "$ROOT/plugin/src/hibiscus/auswertung/daten/Tabellen.java" \
  "$ROOT/plugin/src/hibiscus/auswertung/daten/Ausschluss.java" \
  "$ROOT/plugin/src/hibiscus/auswertung/daten/SteuerPosten.java" \
  "$ROOT/plugin/src/hibiscus/auswertung/daten/BerichtModell.java" \
  "$ROOT/plugin/src/hibiscus/auswertung/daten/BerichtJson.java" \
  "$ROOT/plugin/src/hibiscus/auswertung/daten/BerichtDatei.java" \
  "$ROOT/test/hibiscus/auswertung/daten/DepotReiheTest.java" \
  "$ROOT/test/hibiscus/auswertung/daten/DepotLeserTest.java" \
  "$ROOT/test/hibiscus/auswertung/daten/CashBuchungenTest.java" \
  "$ROOT/test/hibiscus/auswertung/daten/SpiegelKontenTest.java" \
  "$ROOT/test/hibiscus/auswertung/daten/TabellenTest.java" \
  "$ROOT/test/hibiscus/auswertung/daten/AusschlussTest.java" \
  "$ROOT/test/hibiscus/auswertung/daten/SteuerPostenTest.java" \
  "$ROOT/test/hibiscus/auswertung/daten/BerichtJsonTest.java" \
  "$ROOT/test/hibiscus/auswertung/daten/BerichtDateiTest.java" \
  "$ROOT/plugin/src/hibiscus/auswertung/menue/Weiterleitung.java" \
  "$ROOT/test/hibiscus/auswertung/menue/WeiterleitungTest.java" \
  "$ROOT/plugin/src/hibiscus/auswertung/menue/Sprung.java" \
  "$ROOT/test/hibiscus/auswertung/menue/SprungTest.java" \
  "$ROOT/test/hibiscus/auswertung/menue/MenueXmlTest.java" \
  "$ROOT/test/hibiscus/auswertung/gui/HilfeTest.java"

java -cp "$OUT:$H2" hibiscus.auswertung.daten.DepotReiheTest
java -cp "$OUT:$H2" hibiscus.auswertung.daten.DepotLeserTest
java -cp "$OUT:$H2" hibiscus.auswertung.daten.CashBuchungenTest
java -cp "$OUT:$H2" hibiscus.auswertung.daten.SpiegelKontenTest
java -cp "$OUT:$H2" hibiscus.auswertung.daten.TabellenTest
java -cp "$OUT:$H2" hibiscus.auswertung.daten.AusschlussTest
java -cp "$OUT:$H2" hibiscus.auswertung.daten.SteuerPostenTest
java -cp "$OUT:$H2" hibiscus.auswertung.daten.BerichtJsonTest
java -cp "$OUT:$H2" hibiscus.auswertung.daten.BerichtDateiTest
java -cp "$OUT:$H2" hibiscus.auswertung.menue.WeiterleitungTest
java -cp "$OUT:$H2" hibiscus.auswertung.menue.SprungTest "$ROOT/plugin/src"
java -cp "$OUT:$H2" hibiscus.auswertung.menue.MenueXmlTest "$ROOT/plugin/plugin.xml" "$ROOT/plugin/src" "$ROOT/plugin/resources/img"
java -cp "$OUT:$H2" hibiscus.auswertung.gui.HilfeTest "$ROOT/plugin/src/hibiscus/auswertung/gui" "$ROOT/plugin/resources/cockpit/index.html" "$ROOT/plugin/resources/berichte/index.html"
