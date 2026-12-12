# hibiscus-auswertung

Auswertungs-Cockpit als Plugin für [Hibiscus](https://www.willuhn.de/products/hibiscus/) (Jameica).

Ziel: Quicken-ähnliche Auswertungen (Einnahmen/Ausgaben je Monat, Vermögensentwicklung, Kategorien im Vergleich, Monatsübersicht) mit Filtern für Zeitraum, Konten und Kategorien. Hibiscus selbst bleibt unverändert; das Plugin läuft daneben.

## Stand

Version 0.1: Gerüst. Das Plugin fügt im Navigationsbaum den Eintrag **Cockpit** hinzu. Die Ansicht zeigt die Auswertungsseite mit **erfundenen Demo-Daten**. Echte Hibiscus-Daten folgen im nächsten Schritt.

- Die Seite wird im eingebetteten Browser von Jameica gezeigt. Steht dieser auf dem System nicht zur Verfügung, erscheint ein Hinweis mit einem Knopf, der die Seite im Standardbrowser öffnet.
- Im Test unter Linux (ohne WebKit) funktionierte nur der Rückfall. Der eingebettete Browser ist unter Windows noch ungetestet.

## Geplant

1. Anbindung an die echten Hibiscus-Daten (Umsätze, Konten, Kategorien).
2. Depot-Modul (Positionen, Tageskurse, Depotwert) ohne Depot-Viewer.

## Installation

**Einmal von Hand** (ZIP aus dem Repository herunterladen):
`https://toast-kuchen.github.io/hibiscus-auswertung/hibiscus.auswertung/hibiscus.auswertung.zip`
In Jameica im Plugin-Fenster "Plugin manuell installieren…", danach Jameica neu starten.

**Über das Repository** (empfohlen, ermöglicht Updates):
Im Plugin-Fenster "Repositories bearbeiten…" → "Neues Repository hinzufügen…" und eintragen:

```
https://toast-kuchen.github.io/hibiscus-auswertung
```

Danach erscheint das Plugin unter "Verfügbare Plugins".

## Updates

Jede Änderung auf `main` baut automatisch eine neue Version (`0.1.<laufende Nummer>`) und veröffentlicht sie über GitHub Pages. Jameica findet sie über den Reiter "Updates" (oder von selbst, wenn die automatische Suche eingeschaltet ist). Aktiv wird ein Update erst nach einem Neustart von Jameica.

Neuere Jameica-Versionen installieren **unsignierte** Plugins nicht mehr ohne Rückfrage. Es gibt zwei Betriebsarten:

- **Mit einem Klick:** Jameica meldet das Update, du installierst es im Reiter "Updates" und bestätigst die Rückfrage zum fehlenden Herausgeber-Zertifikat.
- **Vollautomatisch:** Das Plugin wird signiert (siehe unten). Dann installiert Jameica Updates ohne Rückfrage, wenn "Automatisch herunterladen und installieren" eingestellt ist.

### Signieren einrichten (optional, einmalig)

1. `tools/create-signing-key.sh` ausführen (benötigt `openssl`). Es erzeugt `signing/private.key` (geheim, steht in `.gitignore`) und `signing/certificate.pem`.
2. `signing/certificate.pem` ins Repository einchecken.
3. Den Inhalt von `signing/private.key` in den Repo-Einstellungen unter *Secrets and variables → Actions* als Secret `PLUGIN_SIGNING_KEY` hinterlegen.
4. Beim ersten Hinzufügen des Repositorys fragt Jameica, ob dem Zertifikat vertraut wird. Den angezeigten Fingerabdruck mit der Ausgabe des Skripts vergleichen.

## Entwicklung

`tools/build-plugin.sh` baut Plugin und Repository nach `build/site`. Benötigt Java 17 und die Quellcode-Ordner von [jameica](https://github.com/willuhn/jameica) und [hibiscus](https://github.com/willuhn/hibiscus) (`JAMEICA_SRC`, `HIBISCUS_SRC`). Die GitHub-Aktion `.github/workflows/release.yml` macht dasselbe bei jedem Push. Einmalig nötig: Repo-Einstellungen → Pages → Source: **GitHub Actions**.

Aufbau:

- `plugin/plugin.xml` Plugin-Beschreibung (Navigationseintrag, Abhängigkeiten)
- `plugin/src/` Java-Code (nur ASCII, Umlaute als `\uXXXX`)
- `plugin/resources/cockpit/` Auswertungsseite und Demo-Daten
- `tools/` Build- und Hilfsskripte

## Hinweise

- Das Repository enthält nur Code und erfundene Demo-Daten, keine echten Konto- oder Depotdaten.
- Hibiscus und Jameica stammen von Olaf Willuhn und stehen unter eigenen Lizenzen. Die Lizenz dieses Plugins ist vorläufig als "GPL v2" in `plugin.xml` eingetragen und noch nicht endgültig festgelegt.
