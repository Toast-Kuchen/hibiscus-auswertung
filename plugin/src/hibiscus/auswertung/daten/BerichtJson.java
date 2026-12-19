package hibiscus.auswertung.daten;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

/**
 * Bereitet die Berichtsdaten (BerichtModell) als JSON fuer die Berichte-Seite auf. Betraege gehen als ganze Cent in die Seite, damit dort
 * nicht mit Kommazahlen gerechnet wird und Summen immer aufgehen. Der Saldo am Anfang eines Kontos (eroeffnung) ist der aktuelle Saldo
 * abzueglich aller Umsaetze, ebenfalls in Cent. Die Klasse kennt weder Jameica noch eine Datenbank.
 */
public final class BerichtJson
{
  private BerichtJson()
  {
  }

  /**
   * @param betrag ein Betrag in Euro.
   * @return der Betrag in ganzen Cent, kaufmaennisch gerundet.
   */
  public static long cent(double betrag)
  {
    return new BigDecimal(betrag).setScale(2, RoundingMode.HALF_UP).movePointRight(2).longValue();
  }

  /**
   * @param nr eine Kontonummer oder IBAN.
   * @return eine IBAN in Vierergruppen ("DE12 3456 ..."), alles andere unveraendert.
   */
  public static String nummer(String nr)
  {
    if (nr == null)
      return "";
    String t = nr.trim();
    String ohne = t.replace(" ", "");
    if (ohne.length() >= 15 && ohne.length() <= 34 && ohne.matches("[A-Za-z]{2}[0-9]{2}[A-Za-z0-9]+"))
    {
      StringBuilder sb = new StringBuilder();
      for (int i = 0; i < ohne.length(); i += 4)
      {
        if (i > 0)
          sb.append(' ');
        sb.append(ohne, i, Math.min(ohne.length(), i + 4));
      }
      return sb.toString().toUpperCase(java.util.Locale.ROOT);
    }
    return t;
  }

  /**
   * @param m die gelesenen Daten.
   * @return die Daten als JSON-Text.
   */
  public static String baue(BerichtModell m)
  {
    StringBuilder sb = new StringBuilder(1 << 16);
    boolean steuer = m.steuer != null && !m.steuer.isEmpty();
    sb.append("{\"meta\":{\"stand\":").append(q(m.stand)).append(",\"steuer\":").append(steuer).append(",\"hinweise\":[");
    for (int i = 0; i < m.hinweise.size(); ++i)
    {
      if (i > 0)
        sb.append(',');
      sb.append(q(m.hinweise.get(i)));
    }
    sb.append("]},\"konten\":[");
    boolean first = true;
    for (BerichtModell.Konto k : m.konten)
    {
      long summe = 0L;
      for (BerichtModell.Buchung b : k.buchungen)
        summe += cent(b.betrag);
      if (!first)
        sb.append(',');
      first = false;
      sb.append("{\"id\":").append(k.id).append(",\"name\":").append(q(k.name)).append(",\"nr\":").append(q(nummer(k.nr)))
        .append(",\"eroeffnung\":").append(cent(k.aktuell) - summe).append('}');
    }
    sb.append("],\"kategorien\":[");
    first = true;
    for (BerichtModell.Kat k : m.kategorien)
    {
      if (!first)
        sb.append(',');
      first = false;
      sb.append("{\"id\":").append(k.id).append(",\"name\":").append(q(k.name)).append(",\"parent\":").append(k.parent == null ? "null" : k.parent.toString())
        .append(",\"umb\":").append(k.umb ? 1 : 0);
      if (steuer)
      {
        SteuerPosten.Info s = m.steuer.get(Integer.valueOf(k.id));
        sb.append(",\"est\":").append(s != null && s.est ? 1 : 0);
        if (s != null && s.posten != null)
          sb.append(",\"posten\":").append(q(s.posten));
      }
      sb.append('}');
    }
    sb.append("],\"buchungen\":[");
    first = true;
    for (BerichtModell.Konto k : m.konten)
    {
      for (BerichtModell.Buchung b : k.buchungen)
      {
        if (!first)
          sb.append(',');
        first = false;
        sb.append("{\"id\":").append(b.id).append(",\"konto\":").append(k.id).append(",\"buch\":").append(q(b.buch)).append(",\"val\":").append(q(b.val))
          .append(",\"cent\":").append(cent(b.betrag)).append(",\"emp\":").append(q(b.emp)).append(",\"vwz\":").append(q(b.vwz))
          .append(",\"gk\":").append(q(nummer(b.gk))).append(",\"kat\":").append(b.kat == null ? "null" : b.kat.toString()).append('}');
      }
    }
    sb.append("]}");
    return sb.toString();
  }

  static String q(String s)
  {
    if (s == null)
      s = "";
    StringBuilder sb = new StringBuilder(s.length() + 2);
    sb.append('"');
    for (int i = 0; i < s.length(); i++)
    {
      char c = s.charAt(i);
      switch (c)
      {
        case '"':
          sb.append("\\\"");
          break;
        case '\\':
          sb.append("\\\\");
          break;
        case '\n':
          sb.append("\\n");
          break;
        case '\r':
          sb.append("\\r");
          break;
        case '\t':
          sb.append("\\t");
          break;
        default:
          if (c < 0x20)
            sb.append(String.format("\\u%04x", Integer.valueOf(c)));
          else
            sb.append(c);
      }
    }
    sb.append('"');
    return sb.toString();
  }
}
