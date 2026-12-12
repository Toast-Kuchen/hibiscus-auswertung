package hibiscus.auswertung.gui;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

import de.willuhn.jameica.system.Application;
import hibiscus.auswertung.AuswertungPlugin;

/**
 * Erzeugt die eigenstaendige HTML-Seite des Cockpits.
 * Die Daten werden direkt in die Seite eingebettet, damit sie ohne Webserver und ohne
 * Nachladen funktioniert (sowohl im eingebetteten Browser als auch im Standardbrowser).
 * Die Daten kommen aus der Hibiscus-Datenbank (siehe CockpitDaten); ohne Daten werden
 * erfundene Demo-Daten eingebettet.
 */
public class CockpitPage
{
  private final static String PLACEHOLDER = "/*COCKPIT_DATA*/null";
  private final static String PLACEHOLDER_STATE = "/*COCKPIT_STATE*/null";

  /**
   * Schreibt die Seite in den Arbeitsordner des Plugins und liefert die Datei.
   * @param data die Cockpit-Daten als JSON. Bei null werden die Demo-Daten verwendet.
   * @param state die zuletzt gemerkten Filter-Einstellungen als JSON. Darf null sein.
   * @return die HTML-Datei.
   * @throws IOException
   */
  public static File write(String data, String state) throws IOException
  {
    String html = read("/cockpit/index.html");
    String json = data != null ? data : read("/cockpit/demo-data.json");

    // JSON ist (bis auf U+2028/2029) gueltiger JavaScript-Code. "</" wird entschaerft,
    // damit die Daten das umgebende script-Element nie beenden koennen.
    json = safe(json);

    int i = html.indexOf(PLACEHOLDER);
    if (i < 0)
      throw new IOException("Platzhalter f\u00fcr die Daten fehlt in cockpit/index.html");
    html = html.substring(0, i) + json + html.substring(i + PLACEHOLDER.length());

    // Gemerkte Filter. Ungueltiges JSON wird verworfen, die Seite prueft die Werte zusaetzlich selbst.
    String st = state != null && state.trim().startsWith("{") && state.length() < 200000 ? safe(state) : "null";
    i = html.indexOf(PLACEHOLDER_STATE);
    if (i >= 0)
      html = html.substring(0, i) + st + html.substring(i + PLACEHOLDER_STATE.length());

    File dir = new File(Application.getPluginLoader().getPlugin(AuswertungPlugin.class).getResources().getWorkPath(), "cockpit");
    if (!dir.exists() && !dir.mkdirs())
      throw new IOException("Ordner kann nicht angelegt werden: " + dir);

    File file = new File(dir, "cockpit.html");
    try (OutputStream os = new FileOutputStream(file))
    {
      os.write(html.getBytes(StandardCharsets.UTF_8));
    }
    return file;
  }

  private static String safe(String json)
  {
    return json.replace("</", "<\\/").replace("\u2028", "\\u2028").replace("\u2029", "\\u2029");
  }

  private static String read(String resource) throws IOException
  {
    try (InputStream is = CockpitPage.class.getResourceAsStream(resource))
    {
      if (is == null)
        throw new IOException("Ressource nicht gefunden: " + resource);
      ByteArrayOutputStream bos = new ByteArrayOutputStream();
      byte[] buf = new byte[8192];
      int n;
      while ((n = is.read(buf)) != -1)
        bos.write(buf, 0, n);
      return new String(bos.toByteArray(), StandardCharsets.UTF_8);
    }
  }
}
