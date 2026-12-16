package hibiscus.auswertung.daten;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Die Einzelbuchungen des Cash-Kontos eines Depots (Trade Republic, Bitpanda): Das Depot-Plugin speichert jede Zeile des
 * CSV-Exports in der Tabelle hibdepot_csv_buchung. Diese Klasse liest sie und ordnet jede Zeile ein, so dass das Cockpit
 * sie als Buchungen auf dem Cash-Konto zeigen kann. Rein lesend; nichts wird veraendert.
 *
 * Einordnung (je Zeile, nach der Art laut Export):
 * - Einzahlung und Auszahlung (TRANSFER..., DEPOSIT, WITHDRAWAL): Umbuchung. Das Geld kommt vom eigenen Konto oder geht dorthin
 *   und steht dort schon; es ist weder Einnahme noch Ausgabe.
 * - Kauf und Verkauf (BUY, SELL): Umbuchung. Das Geld wechselt nur zwischen Cash und Papieren des Depots.
 * - Dividende, Zinsen, Praemie (DIVIDEND, INTEREST_PAYMENT, REFERRAL): Einnahme in einer eigenen Kategorie.
 * - Steuerausgleich (TAX_OPTIMIZATION): Kategorie Steuern (eine Erstattung mindert die Ausgaben).
 * - Gebuehr und Steuer einer Zeile stehen als eigene Buchung in den Kategorien Gebuehren und Steuern (Ausgabe).
 * - Jede andere Art mit einem Betrag: "Nicht zugeordnet" (Einnahme oder Ausgabe nach dem Vorzeichen). Nichts wird geraten.
 * - Zeilen ohne Geldwirkung (Einlieferung, Belohnung in Kryptowerten) ergeben keine Buchung.
 */
public class CashBuchungen
{
  /** Einzahlung auf das Cash-Konto (Umbuchung). */
  public final static String EINZAHLUNG = "EINZAHLUNG";
  /** Auszahlung vom Cash-Konto (Umbuchung). */
  public final static String AUSZAHLUNG = "AUSZAHLUNG";
  /** Kauf eines Papiers aus dem Cash (Umbuchung). */
  public final static String KAUF = "KAUF";
  /** Verkauf eines Papiers, der Erloes geht ins Cash (Umbuchung). */
  public final static String VERKAUF = "VERKAUF";

  /** "Nicht zugeordnet (Einnahmen)": gleiche Nummer wie in {@link CockpitDaten}. */
  public final static int KAT_OHNE_E = -1;
  /** "Nicht zugeordnet (Ausgaben)". */
  public final static int KAT_OHNE_A = -2;
  public final static int KAT_DIVIDENDEN = -11;
  public final static int KAT_ZINSEN = -12;
  public final static int KAT_PRAEMIEN = -13;
  public final static int KAT_GEBUEHREN = -14;
  public final static int KAT_STEUERN = -15;

  /** Die eigenen Kategorien, aufsteigend nach der Reihenfolge, in der sie im Cockpit stehen. */
  public final static int[] KATEGORIEN = { KAT_DIVIDENDEN, KAT_ZINSEN, KAT_PRAEMIEN, KAT_GEBUEHREN, KAT_STEUERN };

  /** Eine Zeile aus der Tabelle der CSV-Zeilen, so weit sie gebraucht wird. */
  static class Zeile
  {
    String tag;
    String art;
    String name;
    BigDecimal betrag;
    BigDecimal gebuehr;
    BigDecimal steuer;
  }

  /** Eine Buchung auf dem Cash-Konto. */
  public static class Eintrag
  {
    private final LocalDate tag;
    private final double betrag;
    private final String empfaenger;
    private final String zweck;
    private final int kategorie;
    private final String art;

    Eintrag(LocalDate tag, double betrag, String empfaenger, String zweck, int kategorie, String art)
    {
      this.tag = tag;
      this.betrag = betrag;
      this.empfaenger = empfaenger;
      this.zweck = zweck;
      this.kategorie = kategorie;
      this.art = art;
    }

    public LocalDate getTag()
    {
      return this.tag;
    }

    /** @return die Geldwirkung auf das Cash mit Vorzeichen (Zugang positiv). */
    public double getBetrag()
    {
      return this.betrag;
    }

    public String getEmpfaenger()
    {
      return this.empfaenger;
    }

    public String getZweck()
    {
      return this.zweck;
    }

    /** @return die Nummer der Kategorie, oder 0 bei einer Umbuchung (dann steht {@link #getArt()}). */
    public int getKategorie()
    {
      return this.kategorie;
    }

    public boolean istUmbuchung()
    {
      return this.kategorie == 0;
    }

    /** @return {@link #EINZAHLUNG}, {@link #AUSZAHLUNG}, {@link #KAUF} oder {@link #VERKAUF} bei einer Umbuchung, sonst null. */
    public String getArt()
    {
      return this.art;
    }
  }

  /** Das Ergebnis des Einlesens. */
  public static class Ergebnis
  {
    private final List<Eintrag> eintraege = new ArrayList<Eintrag>();
    private final Map<String, Integer> unbekannt = new TreeMap<String, Integer>();
    private int zeilen = 0;

    /** @return die Buchungen, aufsteigend nach Tag und Reihenfolge in der Datei. */
    public List<Eintrag> getEintraege()
    {
      return this.eintraege;
    }

    /** @return wie oft jede unbekannte Art mit einem Betrag vorkam (sie stehen unter "Nicht zugeordnet"). */
    public Map<String, Integer> getUnbekannt()
    {
      return this.unbekannt;
    }

    /** @return wie viele Zeilen des Exports gelesen wurden. */
    public int getZeilen()
    {
      return this.zeilen;
    }
  }

  private CashBuchungen()
  {
  }

  /**
   * Der Name einer der eigenen Kategorien.
   * @param id die Nummer.
   * @return der Name oder null bei einer fremden Nummer.
   */
  public static String kategorieName(int id)
  {
    switch (id)
    {
      case KAT_DIVIDENDEN:
        return "Depot-Cash: Dividenden";
      case KAT_ZINSEN:
        return "Depot-Cash: Zinsen";
      case KAT_PRAEMIEN:
        return "Depot-Cash: Pr\u00e4mien";
      case KAT_GEBUEHREN:
        return "Depot-Cash: Geb\u00fchren";
      case KAT_STEUERN:
        return "Depot-Cash: Steuern";
      default:
        return null;
    }
  }

  /**
   * Die Art einer der eigenen Kategorien.
   * @param id die Nummer.
   * @return "E" fuer Einnahmen, "A" fuer Ausgaben, null bei einer fremden Nummer.
   */
  public static String kategorieArt(int id)
  {
    switch (id)
    {
      case KAT_DIVIDENDEN:
      case KAT_ZINSEN:
      case KAT_PRAEMIEN:
        return "E";
      case KAT_GEBUEHREN:
      case KAT_STEUERN:
        return "A";
      default:
        return null;
    }
  }

  /**
   * Liest die Zeilen eines Depots und ordnet sie ein.
   * @param abfrage die Datenbankabfrage.
   * @param depotNummer die Nummer des Depots im Depot-Plugin (Spalte konto_id).
   * @param depotName der Name des Depots, steht als Empfaenger bei Buchungen ohne Papier.
   * @return die Buchungen; leer, wenn das Depot keine Zeilen hat.
   * @throws Exception wenn die Tabelle fehlt (Depot-Plugin vor 0.19) oder nicht lesbar ist.
   */
  public static Ergebnis lese(DepotLeser.Abfrage abfrage, int depotNummer, String depotName) throws Exception
  {
    // Vorher nachsehen (ein gescheiterter Befehl wird von Jameica als Fehler protokolliert, siehe Tabellen).
    if (!Tabellen.tabelleDa(abfrage, "hibdepot_csv_buchung"))
      throw new Exception("Tabelle hibdepot_csv_buchung fehlt");
    Ergebnis erg = new Ergebnis();
    List<Object[]> rows = abfrage.zeilen("select tag, art, name, betrag, gebuehr, steuer from hibdepot_csv_buchung where konto_id = "
        + depotNummer + " order by tag, zeit, transaktion");
    for (Object[] r : rows)
    {
      Zeile z = new Zeile();
      z.tag = r[0] == null ? null : r[0].toString();
      z.art = r[1] == null ? null : r[1].toString();
      z.name = r[2] == null ? null : r[2].toString();
      z.betrag = zahl(r[3]);
      z.gebuehr = zahl(r[4]);
      z.steuer = zahl(r[5]);
      erg.zeilen++;
      ordne(z, depotName, erg);
    }
    return erg;
  }

  private static BigDecimal zahl(Object o)
  {
    return o == null ? null : new BigDecimal(o.toString());
  }

  private static boolean hat(BigDecimal b)
  {
    return b != null && b.signum() != 0;
  }

  /**
   * Ordnet eine Zeile ein und haengt ihre Buchungen an.
   * @param z die Zeile.
   * @param depotName der Name des Depots.
   * @param erg bekommt die Buchungen und die Zahl der unbekannten Arten.
   */
  static void ordne(Zeile z, String depotName, Ergebnis erg)
  {
    if (z.tag == null)
      return;
    LocalDate tag;
    try
    {
      tag = LocalDate.parse(z.tag.length() > 10 ? z.tag.substring(0, 10) : z.tag);
    }
    catch (RuntimeException e)
    {
      return;
    }
    String art = z.art == null ? "" : z.art.trim().toUpperCase(Locale.ROOT);
    String wer = z.name != null && z.name.trim().length() > 0 ? z.name.trim() : depotName;

    String zweck;
    int kat = 0;
    String cashArt = null;
    boolean positiv = z.betrag != null && z.betrag.signum() >= 0;
    boolean bekannt = true;
    if ("BUY".equals(art))
    {
      zweck = "Kauf";
      cashArt = KAUF;
    }
    else if ("SELL".equals(art))
    {
      zweck = "Verkauf";
      cashArt = VERKAUF;
    }
    else if ("DIVIDEND".equals(art))
    {
      zweck = "Dividende";
      kat = KAT_DIVIDENDEN;
    }
    else if ("INTEREST_PAYMENT".equals(art) || "INTEREST".equals(art))
    {
      zweck = "Zinsen";
      kat = KAT_ZINSEN;
    }
    else if ("REFERRAL".equals(art))
    {
      zweck = "Pr\u00e4mie";
      kat = KAT_PRAEMIEN;
    }
    else if ("TAX_OPTIMIZATION".equals(art))
    {
      zweck = "Steuerausgleich";
      kat = KAT_STEUERN;
    }
    else if ("DEPOSIT".equals(art) || "WITHDRAWAL".equals(art) || art.startsWith("TRANSFER"))
    {
      zweck = positiv ? "Einzahlung" : "Auszahlung";
      cashArt = positiv ? EINZAHLUNG : AUSZAHLUNG;
      wer = depotName;
    }
    else
    {
      zweck = "Zeile der Art " + (art.length() == 0 ? "(leer)" : art);
      kat = positiv ? KAT_OHNE_E : KAT_OHNE_A;
      bekannt = false;
    }

    if (hat(z.betrag))
    {
      erg.eintraege.add(new Eintrag(tag, z.betrag.doubleValue(), wer, zweck, kat, cashArt));
      if (!bekannt)
      {
        Integer n = erg.unbekannt.get(art);
        erg.unbekannt.put(art, Integer.valueOf(n == null ? 1 : n.intValue() + 1));
      }
    }
    if (hat(z.gebuehr))
      erg.eintraege.add(new Eintrag(tag, z.gebuehr.doubleValue(), wer, "Geb\u00fchr (" + zweck + ")", KAT_GEBUEHREN, null));
    if (hat(z.steuer))
      erg.eintraege.add(new Eintrag(tag, z.steuer.doubleValue(), wer, "Steuer (" + zweck + ")", KAT_STEUERN, null));
  }
}
