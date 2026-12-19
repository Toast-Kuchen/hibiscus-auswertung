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
 * Erzeugt die eigenstaendige HTML-Seite der Berichte, mit den Daten aus Hibiscus und den gemerkten Vorlagen eingebettet.
 * Die Seite laedt nichts aus dem Netz. Ohne Daten (null) zeigt sie nur den Hinweis, dass keine Daten gelesen werden konnten; es gibt
 * bewusst keine Beispieldaten.
 */
public class BerichtePage
{
  private final static String PLATZ_DATEN = "/*BERICHTE_DATA*/null";
  private final static String PLATZ_ZUSTAND = "/*BERICHTE_STATE*/null";

  /**
   * Schreibt die Seite in den Arbeitsordner des Plugins und liefert die Datei.
   * @param data die Berichtsdaten als JSON; null, wenn sie nicht gelesen werden konnten.
   * @param state die gemerkten Vorlagen und der letzte Zustand als JSON; darf null sein.
   * @return die HTML-Datei.
   * @throws IOException
   */
  public static File write(String data, String state) throws IOException
  {
    String html = read("/berichte/index.html");
    html = ersetze(html, PLATZ_DATEN, data != null && data.trim().startsWith("{") ? safe(data) : "null");
    html = ersetze(html, PLATZ_ZUSTAND, state != null && state.trim().startsWith("{") && state.length() < 400000 ? safe(state) : "null");

    File dir = new File(Application.getPluginLoader().getPlugin(AuswertungPlugin.class).getResources().getWorkPath(), "berichte");
    if (!dir.exists() && !dir.mkdirs())
      throw new IOException("Ordner kann nicht angelegt werden: " + dir);
    File file = new File(dir, "berichte.html");
    schreibe(file, html.getBytes(StandardCharsets.UTF_8));
    return file;
  }

  /**
   * Schreibt ein Dokument zum Drucken in den Arbeitsordner des Plugins (wird bei jedem Druck ueberschrieben).
   * @param html das Dokument.
   * @return die Datei.
   * @throws IOException
   */
  public static File schreibeDruck(String html) throws IOException
  {
    File dir = new File(Application.getPluginLoader().getPlugin(AuswertungPlugin.class).getResources().getWorkPath(), "berichte");
    if (!dir.exists() && !dir.mkdirs())
      throw new IOException("Ordner kann nicht angelegt werden: " + dir);
    File file = new File(dir, "druck.html");
    schreibe(file, html.getBytes(StandardCharsets.UTF_8));
    return file;
  }

  private static void schreibe(File file, byte[] bytes) throws IOException
  {
    try (OutputStream os = new FileOutputStream(file))
    {
      os.write(bytes);
    }
  }

  private static String ersetze(String html, String platz, String wert) throws IOException
  {
    int i = html.indexOf(platz);
    if (i < 0)
      throw new IOException("Platzhalter fehlt in berichte/index.html: " + platz);
    return html.substring(0, i) + wert + html.substring(i + platz.length());
  }

  /** JSON ist (bis auf U+2028/2029) gueltiger JavaScript-Code; "</" wird entschaerft, damit die Daten das script-Element nie beenden. */
  private static String safe(String json)
  {
    return json.replace("</", "<\\/").replace("\u2028", "\\u2028").replace("\u2029", "\\u2029");
  }

  private static String read(String resource) throws IOException
  {
    try (InputStream is = BerichtePage.class.getResourceAsStream(resource))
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
