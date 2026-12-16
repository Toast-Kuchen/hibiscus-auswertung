package hibiscus.auswertung.daten;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Liest die gespeicherten Depotstaende des Depot-Plugins (Tabellen "hibdepot_stand" und "hibdepot_depot") aus der
 * Hibiscus-Datenbank. Es wird nur gelesen, nichts geschrieben.
 *
 * Die Datenbankabfrage steckt hinter {@link Abfrage}, damit die Umwandlung ohne laufendes Jameica geprueft werden kann.
 */
public class DepotLeser
{
  /** Die Abfrage von Zeilen aus der Datenbank. Jede Zeile ist ein Feld je Spalte, in der Reihenfolge des Selects. */
  public interface Abfrage
  {
    /**
     * @param sql die Select-Anweisung ohne Parameter.
     * @return die Zeilen.
     * @throws Exception wenn es die Tabelle nicht gibt oder die Abfrage scheitert.
     */
    List<Object[]> zeilen(String sql) throws Exception;
  }

  /** Ein Depot mit seinen Staenden. */
  public static class Depot
  {
    private final int nummer;
    private String name;
    private String bank = "";
    private final List<DepotReihe.Stand> staende = new ArrayList<DepotReihe.Stand>();
    private final List<DepotReihe.Stand> bargeldStaende = new ArrayList<DepotReihe.Stand>();
    private final List<Boolean> bargeldAngabe = new ArrayList<Boolean>();
    private boolean bargeldVorhanden = false;
    private int anzahlOhneBargeldAngabe = 0;
    private int anzahlFremdeWaehrung = 0;
    private String fremdeWaehrung = null;

    private Depot(int nummer)
    {
      this.nummer = nummer;
      this.name = "Depot " + nummer;
    }

    /** @return die Nummer des Depots im Depot-Plugin (Hibiscus-Konto oder Platzhalter, dann negativ). */
    public int getNummer()
    {
      return this.nummer;
    }

    /** @return der Name des Depots. */
    public String getName()
    {
      return this.name;
    }

    /** @return die Bank oder ein leerer Text. */
    public String getBank()
    {
      return this.bank;
    }

    /** @return die Euro-Staende ohne das Bargeld, aufsteigend nach Tag, je Tag einer. Ohne Angabe zum Bargeld ist es die ganze Summe. */
    public List<DepotReihe.Stand> getStaende()
    {
      return this.staende;
    }

    /** @return das Bargeld zu denselben Tagen wie {@link #getStaende()}; ohne Angabe zum Bargeld 0. */
    public List<DepotReihe.Stand> getBargeldStaende()
    {
      return this.bargeldStaende;
    }

    /** @return true, wenn das Depot Bargeld hat (mindestens ein Stand mit einer Angabe ungleich 0): Dann gibt es ein eigenes Konto dafuer. */
    public boolean hatBargeld()
    {
      return this.bargeldVorhanden;
    }

    /** @return wie viele Staende keine Angabe zum Bargeld haben; sie zaehlen mit ihrer ganzen Summe zum Depot. */
    public int getAnzahlOhneBargeldAngabe()
    {
      return this.anzahlOhneBargeldAngabe;
    }

    /** @return wie viele Staende in einer anderen Waehrung als Euro waren und deshalb fehlen. */
    public int getAnzahlFremdeWaehrung()
    {
      return this.anzahlFremdeWaehrung;
    }

    /** @return die erste gefundene fremde Waehrung oder null. */
    public String getFremdeWaehrung()
    {
      return this.fremdeWaehrung;
    }
  }

  /**
   * Die Kontonummer, unter der das Cockpit ein Depot oder dessen Bargeld fuehrt. Die Bereiche sind eigene, damit keine Nummer eines
   * Hibiscus-Kontos getroffen wird: Depots 1000000 aufwaerts (Platzhalter mit negativer Nummer ab 1500001), Bargeld 2000000 und 2500001.
   * @param depotNummer die Nummer des Depots im Depot-Plugin (Hibiscus-Konto oder Platzhalter, dann negativ).
   * @param bargeld true fuer das Konto mit dem Bargeld des Depots, false fuer das Depot selbst.
   * @return die Kontonummer.
   */
  public static int kontoNummer(int depotNummer, boolean bargeld)
  {
    int basis = bargeld ? 2000000 : 1000000;
    return depotNummer >= 0 ? basis + depotNummer : basis + 500000 - depotNummer;
  }

  /**
   * Der Name des Kontos, unter dem das Cockpit das Cash eines Depots fuehrt, zum Beispiel "Trade Republic Cash".
   * @param depotName der Name des Depots.
   * @return der Name des Cash-Kontos.
   */
  public static String cashKontoName(String depotName)
  {
    return depotName + " Cash";
  }

  /**
   * Liest alle Depots, die mindestens einen Stand haben.
   * @param abfrage die Datenbankabfrage.
   * @return die Depots, aufsteigend nach Nummer; leer, wenn es keine Staende gibt.
   * @throws Exception wenn die Tabelle der Staende fehlt oder nicht lesbar ist.
   */
  public static List<Depot> lese(Abfrage abfrage) throws Exception
  {
    return lese(abfrage, null);
  }

  /**
   * Liest alle Depots, die mindestens einen Stand haben, ohne die ausgeblendeten.
   * @param abfrage die Datenbankabfrage.
   * @param ausgeblendet die Nummern der Depots, die nicht erscheinen sollen (deaktivierte Hibiscus-Konten); darf null sein.
   * @return die Depots, aufsteigend nach Nummer; leer, wenn es keine Staende gibt.
   * @throws Exception wenn die Tabelle der Staende fehlt oder nicht lesbar ist.
   */
  public static List<Depot> lese(Abfrage abfrage, Set<Integer> ausgeblendet) throws Exception
  {
    Map<Integer, Depot> depots = new LinkedHashMap<Integer, Depot>();

    // Ab Version 0.25 des Depot-Plugins hat jeder Stand eine Spalte bargeld; aeltere Tabellen haben sie nicht, dann gibt es kein getrenntes Bargeld.
    // Vorher nachsehen, ob es Tabelle und Spalte gibt: ein gescheiterter Befehl wird von Jameica als Fehler protokolliert und
    // verhindert die automatische Sicherung beim Beenden (siehe Tabellen).
    if (!Tabellen.tabelleDa(abfrage, "hibdepot_stand"))
      throw new Exception("Tabelle hibdepot_stand fehlt");
    List<Object[]> rows;
    boolean mitBargeld = Tabellen.spalteDa(abfrage, "hibdepot_stand", "bargeld");
    if (mitBargeld)
    {
      try
      {
        rows = abfrage.zeilen("select konto_id, tag, summe, waehrung, quelle, bargeld from hibdepot_stand order by konto_id, tag, abgerufen");
      }
      catch (Exception e)
      {
        mitBargeld = false;
        rows = abfrage.zeilen("select konto_id, tag, summe, waehrung, quelle from hibdepot_stand order by konto_id, tag, abgerufen");
      }
    }
    else
      rows = abfrage.zeilen("select konto_id, tag, summe, waehrung, quelle from hibdepot_stand order by konto_id, tag, abgerufen");
    for (Object[] r : rows)
    {
      if (r[0] == null || r[1] == null || r[2] == null)
        continue;
      Integer nr = Integer.valueOf(((Number) r[0]).intValue());
      if (ausgeblendet != null && ausgeblendet.contains(nr))
        continue;
      Depot d = depots.get(nr);
      if (d == null)
      {
        d = new Depot(nr.intValue());
        depots.put(nr, d);
      }
      String w = r[3] == null ? "EUR" : r[3].toString().trim().toUpperCase(Locale.ROOT);
      if (w.length() > 0 && !"EUR".equals(w))
      {
        d.anzahlFremdeWaehrung++;
        if (d.fremdeWaehrung == null)
          d.fremdeWaehrung = w;
        continue;
      }
      LocalDate tag;
      try
      {
        tag = LocalDate.parse(r[1].toString().trim());
      }
      catch (Exception e)
      {
        continue;
      }
      BigDecimal gesamt = new BigDecimal(r[2].toString());
      // Das Bargeld ist der Teil der Summe, der nicht in Papieren steckt. Ohne Angabe (Stand von Hand, Bericht nur mit Summe, aeltere
      // Version des Depot-Plugins) ist nichts zu trennen, und die ganze Summe gehoert zum Depot.
      BigDecimal bargeld = mitBargeld && r.length > 5 && r[5] != null ? new BigDecimal(r[5].toString()) : null;
      double summe = (bargeld != null ? gesamt.subtract(bargeld) : gesamt).doubleValue();
      double bar = bargeld != null ? bargeld.doubleValue() : 0d;
      boolean rechnerisch = "Nachtrag".equals(r[4] == null ? null : r[4].toString());
      // je Tag ein Stand: der spaetere (neuere Abruf) ersetzt den fruehen
      int n = d.staende.size();
      DepotReihe.Stand neu = new DepotReihe.Stand(tag, summe, rechnerisch);
      DepotReihe.Stand neuBar = new DepotReihe.Stand(tag, bar, rechnerisch);
      Boolean angabe = Boolean.valueOf(bargeld != null);
      if (n > 0 && d.staende.get(n - 1).getTag().equals(tag))
      {
        d.staende.set(n - 1, neu);
        d.bargeldStaende.set(n - 1, neuBar);
        d.bargeldAngabe.set(n - 1, angabe);
      }
      else
      {
        d.staende.add(neu);
        d.bargeldStaende.add(neuBar);
        d.bargeldAngabe.add(angabe);
      }
    }

    // Namen aus der Depot-Tabelle; fehlt sie oder ein Eintrag, bleibt "Depot <Nummer>"
    try
    {
      List<Object[]> namen = Tabellen.tabelleDa(abfrage, "hibdepot_depot") ? abfrage.zeilen("select id, name, bank from hibdepot_depot") : new ArrayList<Object[]>();
      for (Object[] r : namen)
      {
        if (r[0] == null)
          continue;
        Depot d = depots.get(Integer.valueOf(((Number) r[0]).intValue()));
        if (d == null)
          continue;
        if (r[1] != null && r[1].toString().trim().length() > 0)
          d.name = r[1].toString().trim();
        if (r[2] != null)
          d.bank = r[2].toString().trim();
      }
    }
    catch (Exception e)
    {
      // Namen sind nur Zierde
    }

    List<Depot> result = new ArrayList<Depot>();
    for (Depot d : depots.values())
    {
      if (d.staende.size() == 0)
        continue;
      for (int i = 0; i < d.staende.size(); i++)
      {
        if (!d.bargeldAngabe.get(i).booleanValue())
          d.anzahlOhneBargeldAngabe++;
        else if (d.bargeldStaende.get(i).getSumme() != 0d)
          d.bargeldVorhanden = true;
      }
      result.add(d);
    }
    java.util.Collections.sort(result, new java.util.Comparator<Depot>()
    {
      public int compare(Depot a, Depot b)
      {
        return a.nummer < b.nummer ? -1 : (a.nummer == b.nummer ? 0 : 1);
      }
    });
    return result;
  }
}
