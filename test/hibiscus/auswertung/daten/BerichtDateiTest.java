package hibiscus.auswertung.daten;

import java.nio.charset.StandardCharsets;

/** Prueft den Dateinamen und die Bytes beim Speichern eines Berichts (nur erfundene Namen). */
public class BerichtDateiTest
{
  private static int fehler = 0;

  private static void gleich(String was, Object soll, Object ist)
  {
    if (soll == null ? ist != null : !soll.equals(ist))
    {
      ++fehler;
      System.out.println("FEHLER: " + was + " soll=<" + soll + "> ist=<" + ist + ">");
    }
  }

  public static void main(String[] args)
  {
    gleich("einfacher Titel", "Kontoauszug November 2026.html", BerichtDatei.dateiname("Kontoauszug November 2026", "html"));
    gleich("csv", "Bericht A.csv", BerichtDatei.dateiname("Bericht A", "csv"));
    gleich("unbekannte Endung wird html", "Bericht A.html", BerichtDatei.dateiname("Bericht A", "exe"));
    gleich("leer", "Bericht.html", BerichtDatei.dateiname("", "html"));
    gleich("null", "Bericht.csv", BerichtDatei.dateiname(null, "csv"));
    gleich("nur Sonderzeichen", "Bericht.html", BerichtDatei.dateiname("<>*?\"|", "html"));
    gleich("Pfadtrenner werden entschaerft", "Konto 1.html", BerichtDatei.dateiname("../Konto 1", "html"));
    gleich("Punkte und Doppelpunkt", "01-11-2026 bis 30-11-2026.html", BerichtDatei.dateiname("01.11.2026 bis 30.11.2026", "html"));
    gleich("Umlaute bleiben", "Gr\u00fc\u00dfe.html", BerichtDatei.dateiname("Gr\u00fc\u00dfe", "html"));
    StringBuilder lang = new StringBuilder();
    for (int i = 0; i < 300; ++i)
      lang.append('x');
    gleich("Laenge begrenzt", 80 + 5, BerichtDatei.dateiname(lang.toString(), "html").length());

    byte[] h = BerichtDatei.bytes("html", "\u00e4");
    gleich("html ohne Bytefolge, UTF-8", 2, h.length);
    byte[] c = BerichtDatei.bytes("csv", "\u00e4;1");
    gleich("csv mit Bytefolge EF BB BF", true, (c[0] & 0xFF) == 0xEF && (c[1] & 0xFF) == 0xBB && (c[2] & 0xFF) == 0xBF);
    gleich("csv Inhalt danach UTF-8", "\u00e4;1", new String(c, 3, c.length - 3, StandardCharsets.UTF_8));
    gleich("null wird leer", 0, BerichtDatei.bytes("html", null).length);
    gleich("csv leer hat nur die Bytefolge", 3, BerichtDatei.bytes("csv", null).length);

    if (fehler > 0)
    {
      System.out.println(fehler + " Fehler");
      System.exit(1);
    }
    System.out.println("BerichtDateiTest: alles in Ordnung");
  }
}
