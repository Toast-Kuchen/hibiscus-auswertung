#!/usr/bin/env bash
# Baut das Plugin "hibiscus.auswertung" und das Jameica-Repository (repository.xml + ZIP).
#
# Benoetigt:
#   JAMEICA_SRC   Ordner mit dem Quellcode von https://github.com/willuhn/jameica
#   HIBISCUS_SRC  Ordner mit dem Quellcode von https://github.com/willuhn/hibiscus
# Optional:
#   VERSION       Versionsnummer (Standard: Inhalt von plugin/VERSION plus ".0")
#   OUT           Ausgabeordner (Standard: build/site)
#   JAVA_RELEASE  Ziel-Java-Version (Standard: 11)
#   SIGN_KEY      Private-Key-Datei (PEM) zum Signieren der ZIP-Datei (SHA1withRSA, wie von Jameica erwartet)
#   SIGN_CERT     Zertifikat (PEM) passend zum Key; wird im Repository veroeffentlicht
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
: "${JAMEICA_SRC:?JAMEICA_SRC fehlt}"
: "${HIBISCUS_SRC:?HIBISCUS_SRC fehlt}"
VERSION="${VERSION:-$(tr -d '\r\n' < "$ROOT/plugin/VERSION").0}"
OUT="${OUT:-$ROOT/build/site}"
JAVA_RELEASE="${JAVA_RELEASE:-11}"
BASE_URL="https://toast-kuchen.github.io/hibiscus-auswertung"
NAME="hibiscus.auswertung"

WORK="$ROOT/build/work"
rm -rf "$WORK" "$OUT"
mkdir -p "$WORK/classes" "$WORK/pkg/$NAME" "$OUT/$NAME"

# Klassenpfad: Bibliotheken von Jameica (ohne fremde Plattform-SWT) und Hibiscus
CP="$(find "$JAMEICA_SRC/lib" -name '*.jar' ! -path "$JAMEICA_SRC/lib/swt/*/*" ! -name splash.jar | tr '\n' ':')"
CP="$CP$JAMEICA_SRC/lib/swt/linux64/swt.jar:$(find "$HIBISCUS_SRC/lib" -name '*.jar' | tr '\n' ':')"

echo "== Kompiliere $NAME $VERSION (Java $JAVA_RELEASE)"
# Die Quellen von Jameica und Hibiscus werden nur zum Pruefen der Typen gelesen, nicht mitkompiliert.
javac -nowarn -encoding ISO-8859-1 --release "$JAVA_RELEASE" -implicit:none \
  -sourcepath "$JAMEICA_SRC/src:$HIBISCUS_SRC/src" -cp "$CP" -d "$WORK/classes" \
  $(find "$ROOT/plugin/src" -name '*.java')

cp -r "$ROOT/plugin/resources/." "$WORK/classes/"

( cd "$WORK/classes" && jar cf "$WORK/pkg/$NAME/$NAME.jar" . )

# plugin.xml mit Version und Download-URL
sed -e "s|version=\"0\.1\.0\"|version=\"$VERSION\"|" "$ROOT/plugin/plugin.xml" > "$WORK/pkg/$NAME/plugin.xml"
grep -q "version=\"$VERSION\"" "$WORK/pkg/$NAME/plugin.xml" || { echo "Version konnte nicht gesetzt werden"; exit 1; }

( cd "$WORK/pkg" && zip -q -r "$OUT/$NAME/$NAME.zip" "$NAME" )
cp "$WORK/pkg/$NAME/plugin.xml" "$OUT/$NAME/plugin.xml"

CERT_ATTR=""
if [ -n "${SIGN_KEY:-}" ] && [ -n "${SIGN_CERT:-}" ]; then
  echo "== Signiere ZIP"
  openssl dgst -sha1 -sign "$SIGN_KEY" -out "$OUT/$NAME/$NAME.zip.sha1" "$OUT/$NAME/$NAME.zip"
  cp "$SIGN_CERT" "$OUT/certificate.pem"
  echo "== Pruefe Signatur gegen das Zertifikat"
  openssl x509 -in "$SIGN_CERT" -pubkey -noout > "$WORK/signatur-pub.pem"
  openssl dgst -sha1 -verify "$WORK/signatur-pub.pem" -signature "$OUT/$NAME/$NAME.zip.sha1" "$OUT/$NAME/$NAME.zip" >/dev/null \
    || { echo "FEHLER: Die Signatur passt nicht zum Zertifikat (Schluessel und Zertifikat gehoeren nicht zusammen)."; exit 1; }
  CERT_ATTR=" certificate=\"$BASE_URL/certificate.pem\""
else
  echo "== Kein Signierschluessel angegeben: ZIP bleibt unsigniert"
fi

# Weitere Plugins, die in demselben Repository erscheinen sollen (Datei tools/weitere-plugins.txt):
# je Zeile "Anzeigename|Plugin-URL" (optional "|Zertifikat-URL"). Die Plugins selbst liegen weiter auf
# ihren eigenen Seiten und werden dort gebaut; hier steht nur der Verweis.
EXTRA_GROUPS=""
EXTRA_LIST=""
if [ -f "$ROOT/tools/weitere-plugins.txt" ]; then
  while IFS='|' read -r gname gurl gcert; do
    case "${gname:-}" in ""|\#*) continue;; esac
    [ -n "${gurl:-}" ] || continue
    gattr=""; [ -n "${gcert:-}" ] && gattr=" certificate=\"$gcert\""
    EXTRA_GROUPS="$EXTRA_GROUPS  <plugins name=\"$gname\"$gattr>
    <plugin url=\"$gurl\"/>
  </plugins>
"
    EXTRA_LIST="$EXTRA_LIST<li>$gname</li>"
  done < "$ROOT/tools/weitere-plugins.txt"
fi

cat > "$OUT/repository.xml" <<XML
<?xml version="1.0" encoding="ISO-8859-1"?>
<repository name="Hibiscus-Erweiterungen">
  <plugins name="Hibiscus-Auswertung"$CERT_ATTR>
    <plugin url="$BASE_URL/$NAME"/>
  </plugins>
$EXTRA_GROUPS</repository>
XML

cat > "$OUT/index.html" <<HTML
<!DOCTYPE html>
<html lang="de"><head><meta charset="utf-8"><title>Hibiscus-Auswertung</title></head>
<body>
<h1>Hibiscus-Auswertung</h1>
<p>Plugin f&uuml;r Hibiscus (Jameica). Version $VERSION.</p>
<p>Repository-URL f&uuml;r Jameica: <code>$BASE_URL</code></p>
<p>Weitere Plugins in diesem Repository:</p><ul>$EXTRA_LIST</ul>
<p>Quellcode: <a href="https://github.com/Toast-Kuchen/hibiscus-auswertung">github.com/Toast-Kuchen/hibiscus-auswertung</a></p>
</body></html>
HTML

echo "== Fertig: $OUT"
ls -l "$OUT" "$OUT/$NAME"
