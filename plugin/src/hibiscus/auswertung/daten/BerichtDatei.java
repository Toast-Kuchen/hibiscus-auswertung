package hibiscus.auswertung.daten;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

/**
 * Kleine Hilfen zum Speichern eines Berichts als Datei: ein sicherer Dateiname und die Bytes. Kennt weder Jameica noch SWT.
 */
public final class BerichtDatei
{
  private BerichtDatei()
  {
  }

  /**
   * @param vorschlag der Name, den die Seite vorschlaegt (zum Beispiel der Titel des Berichts).
   * @param endung "html" oder "csv".
   * @return ein Dateiname nur aus Buchstaben, Ziffern, Leerzeichen und . _ - mit der Endung; nie leer.
   */
  public static String dateiname(String vorschlag, String endung)
  {
    String ext = "csv".equals(endung) ? "csv" : "html";
    StringBuilder sb = new StringBuilder();
    String v = vorschlag == null ? "" : vorschlag;
    for (int i = 0; i < v.length() && sb.length() < 80; ++i)
    {
      char c = v.charAt(i);
      if (Character.isLetterOrDigit(c) || c == ' ' || c == '_' || c == '-')
        sb.append(c);
      else if (c == '.' || c == ':' || c == '/' || c == '\\')
        sb.append('-');
    }
    String name = sb.toString().trim();
    // Punkte am Anfang und Ende vermeiden (versteckte Dateien, Windows schneidet sie ab)
    while (name.startsWith(".") || name.startsWith("-"))
      name = name.substring(1);
    while (name.endsWith(".") || name.endsWith("-") || name.endsWith(" "))
      name = name.substring(0, name.length() - 1);
    if (name.length() == 0)
      name = "Bericht";
    return name + "." + ext;
  }

  /**
   * @param endung "html" oder "csv".
   * @param text der Inhalt.
   * @return die Bytes: UTF-8; eine CSV-Datei mit Bytefolge zu Beginn, damit Excel die Umlaute richtig liest.
   */
  public static byte[] bytes(String endung, String text)
  {
    byte[] b = (text == null ? "" : text).getBytes(StandardCharsets.UTF_8);
    if (!"csv".equals(endung))
      return b;
    ByteArrayOutputStream bos = new ByteArrayOutputStream(b.length + 3);
    bos.write(0xEF);
    bos.write(0xBB);
    bos.write(0xBF);
    bos.write(b, 0, b.length);
    return bos.toByteArray();
  }
}
