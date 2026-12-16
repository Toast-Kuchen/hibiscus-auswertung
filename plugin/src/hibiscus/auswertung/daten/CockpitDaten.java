package hibiscus.auswertung.daten;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.rmi.RemoteException;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import de.willuhn.datasource.GenericObjectNode;
import de.willuhn.datasource.rmi.DBIterator;
import de.willuhn.datasource.rmi.ResultSetExtractor;
import de.willuhn.jameica.hbci.Settings;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.hbci.rmi.KontoType;
import de.willuhn.jameica.hbci.rmi.Umsatz;
import de.willuhn.jameica.hbci.rmi.UmsatzTyp;
import de.willuhn.jameica.hbci.server.UmsatzTypUtil;
import de.willuhn.logging.Logger;

/**
 * Liest Konten, Umsaetze und Kategorien (nur lesend) aus der Hibiscus-Datenbank und
 * erzeugt daraus die JSON-Daten fuer das Cockpit.
 *
 * Regeln:
 * - Deaktivierte Konten fehlen ganz. Depotkonten (Wertpapier- und Fondsdepots) von Hibiscus werden ausgelassen, ebenso vom Depot-Viewer erzeugte Umsaetze.
 * - Die Depotstaende des Depot-Plugins (Tabellen hibdepot_*) kommen als Pseudo-Konten vom Typ WERTPAPIERDEPOT hinzu,
 *   nur mit Salden (Vermoegensentwicklung), ohne Buchungen. Zwischen zwei Staenden wird linear interpoliert.
 * - Das Bargeld eines Depots (Verrechnungskonto, Guthaben) ist ein eigenes Pseudo-Konto vom Typ DEPOTBARGELD ("<Depot> Cash"); das
 *   Depot selbst zaehlt nur die Papiere. Beide zusammen ergeben die gespeicherte Summe.
 * - Das Cash-Konto von Trade Republic und Bitpanda hat zusaetzlich die Einzelbuchungen aus den CSV-Zeilen des Depot-Plugins
 *   (Einordnung siehe {@link CashBuchungen}); seine Salden bleiben die gespeicherten Staende.
 * - Die Kategorie eines Umsatzes ist die, die Hibiscus selbst anzeigt (feste Zuordnung oder Suchmuster).
 * - Kategorien, die in Hibiscus von Auswertungen ausgeschlossen sind, zaehlen als Umbuchung.
 * - Umsaetze ohne Kategorie erscheinen in den Pseudo-Kategorien "Nicht zugeordnet".
 * - Salden werden vom aktuellen Kontosaldo aus rueckwaerts aus den Umsaetzen errechnet.
 */
public class CockpitDaten
{
  private final static int ID_UNZUGEORDNET_E = CashBuchungen.KAT_OHNE_E;
  private final static int ID_UNZUGEORDNET_A = CashBuchungen.KAT_OHNE_A;
  /** Nummern der Buchungen auf Cash-Konten beginnen hier, damit keine Nummer eines Hibiscus-Umsatzes getroffen wird. */
  private final static int ID_CASH_BUCHUNG = 1500000000;

  private static class Kat
  {
    int id;
    String name;
    Integer parent;
    int typ;
    boolean skip;
    double summe;
    String art;
  }

  private static class Buchung
  {
    int id;
    Date datum;
    double betrag;
    String empfaenger;
    String zweck;
    Integer kat;
    boolean umbuchung;
    /** Name der Kategorie, wenn die Buchung wegen dieser Kategorie als Umbuchung gilt (von Auswertungen ausgeschlossen), sonst null. */
    String ukat;
    /** Nur bei Buchungen auf einem Cash-Konto: EINZAHLUNG, AUSZAHLUNG, KAUF oder VERKAUF (Umbuchungen), sonst null. */
    String art;
  }

  private static class Kto
  {
    int id;
    String name;
    String typ;
    String bank;
    double aktuell;
    List<Buchung> buchungen = new ArrayList<Buchung>();
    /** Nur bei Depots des Depot-Plugins: die Wertreihe je Tag (sonst null). */
    DepotReihe.Ergebnis reihe;
  }

  /**
   * Liest die Daten und liefert sie als JSON-Text.
   * @return JSON.
   * @throws Exception
   */
  public static String lade() throws Exception
  {
    long t0 = System.currentTimeMillis();
    List<String> diag = new ArrayList<String>();
    SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd");

    ////////////////////////////////////////////////////////////////////////
    // Kategorien
    Map<Integer, Kat> kats = new LinkedHashMap<Integer, Kat>();
    // Kategorien mit dem Haeckchen "In Auswertungen ignorieren"; was darunter liegt, erbt es (siehe Ausschluss)
    Set<Integer> mitHaken = new HashSet<Integer>();
    boolean haekchenFehler = false;
    DBIterator<UmsatzTyp> kit = UmsatzTypUtil.getAll();
    while (kit.hasNext())
    {
      UmsatzTyp ut = kit.next();
      Kat k = new Kat();
      k.id = Integer.parseInt(ut.getID());
      k.name = ut.getName();
      GenericObjectNode p = ut.getParent();
      k.parent = p == null ? null : Integer.valueOf(Integer.parseInt(p.getID()));
      k.typ = ut.getTyp();
      try
      {
        if (ut.hasFlag(UmsatzTyp.FLAG_SKIP_REPORTS))
          mitHaken.add(Integer.valueOf(k.id));
      }
      catch (Throwable t)
      {
        // aeltere Hibiscus-Version ohne das Haekchen: Umbuchungen sind dann nicht erkennbar (steht unter den Hinweisen)
        haekchenFehler = true;
      }
      kats.put(Integer.valueOf(k.id), k);
    }
    for (Kat k : kats.values())
    {
      // Oberkategorie, die es nicht (mehr) gibt: wie Hibiscus als oberste Ebene behandeln
      if (k.parent != null && !kats.containsKey(k.parent))
        k.parent = null;
    }
    // Ausgeschlossen ist eine Kategorie mit dem Haeckchen und alles darunter
    Map<Integer, Integer> eltern = new HashMap<Integer, Integer>();
    for (Kat k : kats.values())
      eltern.put(Integer.valueOf(k.id), k.parent);
    Set<Integer> ausgeschlossen = Ausschluss.berechne(eltern, mitHaken);
    for (Kat k : kats.values())
      k.skip = ausgeschlossen.contains(Integer.valueOf(k.id));

    ////////////////////////////////////////////////////////////////////////
    // Konten und Umsaetze
    List<Kto> konten = new ArrayList<Kto>();
    List<String> depots = new ArrayList<String>();
    List<String> fremd = new ArrayList<String>();
    List<String> deaktiviert = new ArrayList<String>();
    List<String> gespiegelt = new ArrayList<String>();
    Set<Integer> spiegel = SpiegelKonten.lese(abfrage());
    Set<Integer> ausgeblendet = new HashSet<Integer>();
    int anzUmsaetze = 0, anzOhneKat = 0, anzUmbuchung = 0, anzDepotViewer = 0, anzKatFehler = 0, anzOhneDatum = 0;
    double summeOhneKat = 0d;

    DBIterator<Konto> konIt = Settings.getDBService().createList(Konto.class);
    konIt.setOrder("ORDER BY id");
    while (konIt.hasNext())
    {
      Konto konto = konIt.next();
      String name = konto.getBezeichnung();
      if (name == null || name.trim().length() == 0)
        name = ((konto.getName() == null ? "" : konto.getName() + " ") + (konto.getKontonummer() == null ? "" : konto.getKontonummer())).trim();
      if (name.length() == 0)
        name = "Konto " + konto.getID();

      // Deaktivierte Konten erscheinen nirgends (wie in Hibiscus selbst); ihre Daten bleiben in der Datenbank.
      if (konto.hasFlag(Konto.FLAG_DISABLED))
      {
        deaktiviert.add(name);
        ausgeblendet.add(Integer.valueOf(Integer.parseInt(konto.getID())));
        continue;
      }

      // Konten, in die das Depot-Plugin Cash oder Depotwert eines Brokers als Saldo schreibt, sind Kopien von Werten aus dem Depot-Plugin: nicht noch einmal zaehlen.
      if (spiegel.contains(Integer.valueOf(Integer.parseInt(konto.getID()))))
      {
        gespiegelt.add(name);
        continue;
      }

      KontoType kt = null;
      try
      {
        kt = KontoType.find(konto.getAccountType());
      }
      catch (Throwable t)
      {
        // Kontotyp unbekannt: als Girokonto behandeln
      }
      if (kt == KontoType.WERTPAPIERDEPOT || kt == KontoType.FONDSDEPOT)
      {
        depots.add(name);
        continue;
      }

      Kto c = new Kto();
      c.id = Integer.parseInt(konto.getID());
      c.name = name;
      c.typ = typFuer(kt);
      c.bank = konto.getBLZ() == null ? "" : konto.getBLZ();
      c.aktuell = konto.getSaldo();
      String w = konto.getWaehrung();
      if (w != null && w.trim().length() > 0 && !"EUR".equalsIgnoreCase(w.trim()))
        fremd.add(name + " (" + w.trim() + ")");

      DBIterator<Umsatz> ul = Settings.getDBService().createList(Umsatz.class);
      ul.addFilter("konto_id = ?", Integer.valueOf(c.id));
      ul.setOrder("ORDER BY datum,id");
      while (ul.hasNext())
      {
        Umsatz u = ul.next();
        String kom = u.getKommentar();
        if (kom != null && kom.toLowerCase(Locale.ROOT).contains("depotviewer"))
        {
          anzDepotViewer++;
          continue;
        }
        Date d = u.getDatum();
        if (d == null)
        {
          anzOhneDatum++;
          continue;
        }

        Buchung b = new Buchung();
        b.id = Integer.parseInt(u.getID());
        b.datum = d;
        b.betrag = u.getBetrag();
        b.empfaenger = nz(u.getGegenkontoName());
        b.zweck = zweck(u);

        UmsatzTyp ut = null;
        try
        {
          ut = u.getUmsatzTyp();
        }
        catch (Exception e)
        {
          anzKatFehler++;
        }
        Kat k = ut == null ? null : kats.get(Integer.valueOf(Integer.parseInt(ut.getID())));
        if (k != null && k.skip)
        {
          b.umbuchung = true;
          b.ukat = k.name;
          anzUmbuchung++;
        }
        else if (k != null)
        {
          b.kat = Integer.valueOf(k.id);
          k.summe += b.betrag;
        }
        else
        {
          anzOhneKat++;
          summeOhneKat += b.betrag;
          b.kat = Integer.valueOf(b.betrag >= 0 ? ID_UNZUGEORDNET_E : ID_UNZUGEORDNET_A);
        }
        c.buchungen.add(b);
        anzUmsaetze++;
      }
      konten.add(c);
    }
    int anzKonten = konten.size();

    ////////////////////////////////////////////////////////////////////////
    // Depots des Depot-Plugins: Staende (Salden); nur das Cash-Konto hat Buchungen (aus den CSV-Zeilen)
    List<String> depotHinweise = new ArrayList<String>();
    Set<Integer> cashKategorien = new java.util.TreeSet<Integer>();
    int anzDepots = depotsEinlesen(konten, depotHinweise, ausgeblendet, cashKategorien);
    int cashNr = ID_CASH_BUCHUNG;
    for (Kto c : konten)
    {
      if ("DEPOTBARGELD".equals(c.typ))
      {
        for (Buchung bu : c.buchungen)
          bu.id = cashNr++;
      }
    }

    ////////////////////////////////////////////////////////////////////////
    // Art (Einnahme/Ausgabe) der Kategorien: Unterkategorien erben von der obersten Ebene,
    // eine oberste Kategorie vom Typ "egal" richtet sich nach ihrer Nettosumme.
    Map<Integer, Double> wurzelSumme = new HashMap<Integer, Double>();
    for (Kat k : kats.values())
    {
      Kat w = wurzel(k, kats);
      Double s = wurzelSumme.get(Integer.valueOf(w.id));
      wurzelSumme.put(Integer.valueOf(w.id), Double.valueOf((s == null ? 0d : s.doubleValue()) + k.summe));
    }
    int anzTypAbweichung = 0;
    for (Kat k : kats.values())
    {
      Kat w = wurzel(k, kats);
      if (w.typ == UmsatzTyp.TYP_EINNAHME)
        k.art = "E";
      else if (w.typ == UmsatzTyp.TYP_AUSGABE)
        k.art = "A";
      else
        k.art = wurzelSumme.get(Integer.valueOf(w.id)).doubleValue() > 0d ? "E" : "A";
      if (w != k && (k.typ == UmsatzTyp.TYP_EINNAHME || k.typ == UmsatzTyp.TYP_AUSGABE)
          && !k.art.equals(k.typ == UmsatzTyp.TYP_EINNAHME ? "E" : "A"))
        anzTypAbweichung++;
    }

    ////////////////////////////////////////////////////////////////////////
    // Zeitraum und Salden
    Date heute = new Date();
    String stand = df.format(heute);
    Date erste = null;
    for (Kto c : konten)
    {
      Date d = null;
      if (c.buchungen.size() > 0)
        d = c.buchungen.get(0).datum;
      if (c.reihe != null)
      {
        Date r = java.sql.Date.valueOf(c.reihe.getErster());
        if (d == null || r.before(d))
          d = r;
      }
      if (d != null && (erste == null || d.before(erste)))
        erste = d;
    }
    Calendar startCal = new GregorianCalendar();
    startCal.setTime(erste != null ? erste : heute);
    if (erste == null)
      startCal.add(Calendar.MONTH, -12);
    startCal.set(Calendar.DAY_OF_MONTH, 1);
    String start = df.format(startCal.getTime());

    ////////////////////////////////////////////////////////////////////////
    // JSON schreiben
    StringBuilder sb = new StringBuilder(1 << 20);
    sb.append("{\"meta\":{\"stand\":").append(q(stand));
    sb.append(",\"start\":").append(q(start));
    sb.append(",\"waehrung\":\"EUR\",\"quelle\":\"live\",\"diagnose\":[");

    diag.add("Die Zahlen stammen aus der Hibiscus-Datenbank dieser Jameica-Umgebung und werden nur gelesen, nichts wird ver\u00e4ndert.");
    diag.add(anzKonten + " Konten und " + anzUmsaetze + " Ums\u00e4tze \u00fcbernommen.");
    if (deaktiviert.size() > 0)
      diag.add("Deaktivierte Konten sind ausgeblendet (in Hibiscus wieder aktivierbar): " + join(deaktiviert) + ".");
    if (gespiegelt.size() > 0)
      diag.add("Konten, in die das Depot-Plugin Werte schreibt, sind nicht mitgez\u00e4hlt (ihr Saldo ist eine Kopie; Cash und Depotwert kommen aus dem Depot-Plugin): " + join(gespiegelt) + ".");
    if (depots.size() > 0)
      diag.add("Depotkonten von Hibiscus ausgelassen (sie haben keine Ums\u00e4tze; ihre Werte kommen, wenn vorhanden, aus dem Depot-Plugin): " + join(depots) + ".");
    for (String h : depotHinweise)
      diag.add(h);
    if (anzDepotViewer > 0)
      diag.add(anzDepotViewer + " vom Depot-Viewer erzeugte Ums\u00e4tze wurden ignoriert (sonst w\u00e4ren sie doppelt gez\u00e4hlt).");
    diag.add(anzUmbuchung + " Ums\u00e4tze sind Umbuchungen (Kategorien mit \"In Auswertungen ignorieren\") und z\u00e4hlen weder als Einnahme noch als Ausgabe.");
    if (haekchenFehler)
      diag.add("Diese Hibiscus-Version liefert das H\u00e4kchen \"In Auswertungen ignorieren\" nicht; Umbuchungen lassen sich hier nicht erkennen.");
    else if (mitHaken.isEmpty())
      diag.add("Keine Kategorie hat das H\u00e4kchen \"In Auswertungen ignorieren\"; alle Ums\u00e4tze mit Kategorie z\u00e4hlen als Einnahme oder Ausgabe.");
    else
    {
      List<String> haken = new ArrayList<String>();
      for (Integer id : mitHaken)
      {
        Kat hk = kats.get(id);
        if (hk != null)
          haken.add(hk.name);
      }
      java.util.Collections.sort(haken);
      String namen = join(haken.size() > 12 ? haken.subList(0, 12) : haken);
      diag.add("Kategorien mit dem H\u00e4kchen \"In Auswertungen ignorieren\" (die Unterkategorien erben es): " + namen
          + (haken.size() > 12 ? " und " + (haken.size() - 12) + " weitere" : "") + ".");
    }
    diag.add(anzOhneKat + " Ums\u00e4tze haben keine Kategorie (Nettobetrag " + betragText(summeOhneKat) + "). Sie stehen unter \"Nicht zugeordnet\".");
    if (anzKatFehler > 0)
      diag.add(anzKatFehler + " Ums\u00e4tze konnten wegen eines fehlerhaften Suchmusters in einer Kategorie nicht zugeordnet werden.");
    if (anzTypAbweichung > 0)
      diag.add(anzTypAbweichung + " Kategorien haben einen anderen Typ (Einnahme/Ausgabe) als ihre Oberkategorie und wurden der Oberkategorie angepasst.");
    if (fremd.size() > 0)
      diag.add("Konten in anderer W\u00e4hrung (Betr\u00e4ge nicht umgerechnet): " + join(fremd) + ".");
    if (anzOhneDatum > 0)
      diag.add(anzOhneDatum + " Ums\u00e4tze ohne Datum wurden ausgelassen.");
    diag.add("Salden werden vom aktuellen Kontosaldo aus r\u00fcckw\u00e4rts aus den Ums\u00e4tzen berechnet. Ein Konto z\u00e4hlt in der Verm\u00f6gensentwicklung erst ab seinem ersten Umsatz; davor gilt es als nicht vorhanden. Der Beginn l\u00e4sst sich in der Karte \"Konten\" je Konto \u00e4ndern. Fehlen Ums\u00e4tze, sind die \u00e4lteren Salden um den fehlenden Betrag verschoben.");
    List<String> ohneUms = new ArrayList<String>();
    for (Kto c : konten)
    {
      if (c.reihe == null && c.buchungen.isEmpty())
        ohneUms.add(c.name);
    }
    if (ohneUms.size() > 0)
      diag.add("Konten ohne Ums\u00e4tze (ihr aktueller Saldo gilt f\u00fcr den ganzen Zeitraum, solange kein Beginn eingestellt ist): " + join(ohneUms) + ".");

    for (int i = 0; i < diag.size(); i++)
    {
      if (i > 0)
        sb.append(',');
      sb.append(q(diag.get(i)));
    }
    sb.append("]}");

    // Konten
    sb.append(",\"konten\":[");
    for (int i = 0; i < konten.size(); i++)
    {
      Kto c = konten.get(i);
      if (i > 0)
        sb.append(',');
      sb.append("{\"id\":").append(c.id).append(",\"name\":").append(q(c.name)).append(",\"typ\":").append(q(c.typ));
      sb.append(",\"bank\":").append(q(c.bank)).append(",\"aktuell\":").append(n(c.aktuell));
      // Beginn: Tag des ersten Umsatzes (Depots haben ihre eigene Reihe und brauchen keinen)
      if (c.reihe == null && !c.buchungen.isEmpty())
        sb.append(",\"beginn\":").append(q(df.format(c.buchungen.get(0).datum)));
      sb.append('}');
    }
    sb.append(']');

    // Kategorien
    sb.append(",\"kategorien\":[");
    boolean first = true;
    for (Kat k : kats.values())
    {
      if (k.skip)
        continue;
      if (!first)
        sb.append(',');
      first = false;
      sb.append("{\"id\":").append(k.id).append(",\"name\":").append(q(k.name)).append(",\"parent\":");
      sb.append(k.parent == null ? "null" : k.parent.toString()).append(",\"art\":").append(q(k.art)).append('}');
    }
    if (!first)
      sb.append(',');
    sb.append("{\"id\":").append(ID_UNZUGEORDNET_E).append(",\"name\":\"Nicht zugeordnet (Einnahmen)\",\"parent\":null,\"art\":\"E\"}");
    sb.append(",{\"id\":").append(ID_UNZUGEORDNET_A).append(",\"name\":\"Nicht zugeordnet (Ausgaben)\",\"parent\":null,\"art\":\"A\"}");
    for (Integer id : cashKategorien)
      sb.append(",{\"id\":").append(id).append(",\"name\":").append(q(CashBuchungen.kategorieName(id.intValue()))).append(",\"parent\":null,\"art\":")
          .append(q(CashBuchungen.kategorieArt(id.intValue()))).append('}');
    sb.append(']');

    // Salden: Monatsenden plus aktueller Stand, rueckwaerts vom Kontosaldo gerechnet
    sb.append(",\"salden\":[");
    first = true;
    for (Kto c : konten)
    {
      if (c.reihe != null)
      {
        // Depot: je Tag ein Wert (Staende und Interpolation), beginnend mit 0 am Tag vor dem ersten Stand
        for (int i = 0; i < c.reihe.getTage().size(); i++)
          first = salden(sb, first, c.id, c.reihe.getTage().get(i).toString(), c.reihe.getWerte().get(i).doubleValue());
        continue;
      }
      List<Buchung> bl = c.buchungen;
      int n = bl.size();
      double[] nach = new double[n];
      double lauf = c.aktuell;
      for (int i = n - 1; i >= 0; i--)
      {
        nach[i] = lauf;
        lauf -= bl.get(i).betrag;
      }
      double eroeffnung = lauf;

      if (n > 0)
      {
        Calendar cal = new GregorianCalendar();
        cal.setTime(bl.get(0).datum);
        cal.set(Calendar.DAY_OF_MONTH, 1);
        cal.add(Calendar.DAY_OF_MONTH, -1);
        first = salden(sb, first, c.id, df.format(cal.getTime()), eroeffnung);

        // Monatsenden vom Monat der ersten Buchung bis zum Vormonat von heute
        Calendar ende = new GregorianCalendar();
        ende.setTime(bl.get(0).datum);
        ende.set(Calendar.DAY_OF_MONTH, 1);
        ende.add(Calendar.MONTH, 1);
        ende.add(Calendar.DAY_OF_MONTH, -1); // Ende des ersten Monats
        int idx = 0;
        double akt = eroeffnung;
        while (df.format(ende.getTime()).compareTo(stand) < 0)
        {
          String es = df.format(ende.getTime());
          while (idx < n && df.format(bl.get(idx).datum).compareTo(es) <= 0)
          {
            akt = nach[idx];
            idx++;
          }
          first = salden(sb, first, c.id, es, akt);
          ende.set(Calendar.DAY_OF_MONTH, 1);
          ende.add(Calendar.MONTH, 2);
          ende.add(Calendar.DAY_OF_MONTH, -1);
        }
      }
      first = salden(sb, first, c.id, stand, c.aktuell);
    }
    sb.append(']');

    // Buchungen
    sb.append(",\"buchungen\":[");
    first = true;
    for (Kto c : konten)
    {
      for (Buchung b : c.buchungen)
      {
        if (!first)
          sb.append(',');
        first = false;
        sb.append("{\"datum\":").append(q(df.format(b.datum))).append(",\"konto\":").append(c.id);
        sb.append(",\"betrag\":").append(n(b.betrag));
        sb.append(",\"empfaenger\":").append(q(b.empfaenger)).append(",\"zweck\":").append(q(b.zweck));
        sb.append(",\"kategorie\":").append(b.kat == null ? "null" : b.kat.toString());
        sb.append(",\"umbuchung\":").append(b.umbuchung ? 1 : 0).append(",\"id\":").append(b.id);
        if (b.art != null)
          sb.append(",\"art\":").append(q(b.art));
        if (b.ukat != null)
          sb.append(",\"ukat\":").append(q(b.ukat));
        sb.append('}');
      }
    }
    sb.append("]}");

    Logger.info("cockpit data built: " + anzKonten + " accounts, " + anzDepots + " depots, " + anzUmsaetze + " bookings, " + (System.currentTimeMillis() - t0) + " ms");
    return sb.toString();
  }

  /** @return die Abfrage auf die Datenbank von Hibiscus (nur lesend). */
  private static DepotLeser.Abfrage abfrage()
  {
    return new DepotLeser.Abfrage()
    {
      @SuppressWarnings("unchecked")
      public List<Object[]> zeilen(String sql) throws Exception
      {
        return (List<Object[]>) Settings.getDBService().execute(sql, new Object[0], new ResultSetExtractor()
        {
          public Object extract(ResultSet rs) throws RemoteException, SQLException
          {
            List<Object[]> rows = new ArrayList<Object[]>();
            ResultSetMetaData md = rs.getMetaData();
            int cols = md.getColumnCount();
            while (rs.next())
            {
              Object[] row = new Object[cols];
              for (int i = 0; i < cols; ++i)
                row[i] = rs.getObject(i + 1);
              rows.add(row);
            }
            return rows;
          }
        });
      }
    };
  }

  /**
   * Liest die Depotstaende des Depot-Plugins und haengt je Depot ein Pseudo-Konto an. Fehlt das Plugin oder hat es noch
   * keine Staende, bleibt alles wie es war.
   * @param konten die Kontenliste, bekommt die Depots am Ende.
   * @param hinweise bekommt die Zeilen fuer "Hinweise zu den Daten".
   * @param ausgeblendet die Nummern deaktivierter Hibiscus-Konten; deren Depots bleiben weg.
   * @param cashKategorien bekommt die Nummern der eigenen Kategorien, die eine Cash-Buchung benutzt.
   * @return die Zahl der angehaengten Depots.
   */
  private static int depotsEinlesen(List<Kto> konten, List<String> hinweise, final Set<Integer> ausgeblendet, Set<Integer> cashKategorien)
  {
    DepotLeser.Abfrage abfrage = abfrage();
    List<DepotLeser.Depot> liste;
    try
    {
      liste = DepotLeser.lese(abfrage, ausgeblendet);
    }
    catch (Exception e)
    {
      Logger.info("cockpit: no depot data read (" + e.getMessage() + ")");
      hinweise.add("Depotwerte: Das Depot-Plugin hat keine gespeicherten St\u00e4nde geliefert (nicht installiert oder noch nichts abgerufen). Depots fehlen deshalb in der Verm\u00f6gensentwicklung.");
      return 0;
    }
    if (liste.size() == 0)
    {
      hinweise.add("Depotwerte: Das Depot-Plugin hat noch keine gespeicherten St\u00e4nde. Depots fehlen deshalb in der Verm\u00f6gensentwicklung.");
      return 0;
    }

    SimpleDateFormat anzeige = new SimpleDateFormat("dd.MM.yyyy");
    LocalDate heute = LocalDate.now();
    int angehaengt = 0;
    for (DepotLeser.Depot d : liste)
    {
      if (d.getAnzahlFremdeWaehrung() > 0)
        hinweise.add("Depot " + d.getName() + ": " + d.getAnzahlFremdeWaehrung() + " Stand/St\u00e4nde in " + d.getFremdeWaehrung() + " ausgelassen (nicht in Euro, nicht umgerechnet).");
      DepotReihe.Ergebnis r = DepotReihe.berechne(d.getStaende(), heute);
      if (r == null)
        continue;

      Kto c = new Kto();
      // eigene Nummernbereiche, damit keine Nummer eines Hibiscus-Kontos getroffen wird
      c.id = DepotLeser.kontoNummer(d.getNummer(), false);
      c.name = d.getName();
      c.typ = "WERTPAPIERDEPOT";
      c.bank = d.getBank();
      c.aktuell = r.getLetzterWert();
      c.reihe = r;
      konten.add(c);
      angehaengt++;

      // Das Bargeld des Depots (Verrechnungskonto, Guthaben) ist ein eigenes Konto, damit es sich im Filter ab- und anwaehlen laesst.
      // Depot und Bargeld ergeben an jedem Tag zusammen die gespeicherte Summe.
      if (d.hatBargeld())
      {
        // Die Einzelbuchungen des Cash-Kontos stammen aus den CSV-Zeilen (Trade Republic, Bitpanda); andere Depots haben keine.
        // Mit Buchungen springt das Cash nur an Buchungstagen: Zwischen zwei Staenden gilt der fruehere unveraendert (Stufen).
        CashBuchungen.Ergebnis cb = null;
        try
        {
          cb = CashBuchungen.lese(abfrage, d.getNummer(), d.getName());
        }
        catch (Exception ex)
        {
          // Depot-Plugin vor 0.19 (Tabelle der CSV-Zeilen fehlt) oder nicht lesbar: das Cash-Konto hat dann nur den Verlauf
          Logger.info("cockpit: no cash bookings read for depot " + d.getNummer() + " (" + ex.getMessage() + ")");
        }
        boolean stufen = cb != null && cb.getEintraege().size() > 0;
        DepotReihe.Ergebnis rb = DepotReihe.berechne(d.getBargeldStaende(), heute, stufen);
        if (rb != null)
        {
          Kto b = new Kto();
          b.id = DepotLeser.kontoNummer(d.getNummer(), true);
          b.name = DepotLeser.cashKontoName(d.getName());
          b.typ = "DEPOTBARGELD";
          b.bank = d.getBank();
          b.aktuell = rb.getLetzterWert();
          b.reihe = rb;
          konten.add(b);
          String hb = "Depot " + d.getName() + ": Das Cash steht getrennt im Konto \u201e" + b.name + "\u201c; das Depot selbst enth\u00e4lt nur die Papiere.";
          if (d.getAnzahlOhneBargeldAngabe() > 0)
            hb += " " + d.getAnzahlOhneBargeldAngabe() + " St\u00e4nde haben keine Angabe zum Cash (Stand von Hand oder alter Bericht); sie z\u00e4hlen mit der ganzen Summe zum Depot.";
          if (stufen)
            hb += " Das Cash ist aus den Buchungen gerechnet und gilt zwischen zwei Buchungstagen unver\u00e4ndert (Stufen, keine Linie).";
          hinweise.add(hb);

          if (stufen)
          {
            int lfd = 0;
            for (CashBuchungen.Eintrag e : cb.getEintraege())
            {
              Buchung bu = new Buchung();
              bu.datum = java.sql.Date.valueOf(e.getTag());
              bu.betrag = e.getBetrag();
              bu.empfaenger = e.getEmpfaenger();
              bu.zweck = e.getZweck();
              if (e.istUmbuchung())
              {
                bu.umbuchung = true;
                bu.art = e.getArt();
              }
              else
              {
                bu.kat = Integer.valueOf(e.getKategorie());
                if (CashBuchungen.kategorieName(e.getKategorie()) != null)
                  cashKategorien.add(Integer.valueOf(e.getKategorie()));
              }
              b.buchungen.add(bu);
              lfd++;
            }
            hinweise.add("Depot " + d.getName() + ": " + lfd + " Buchungen auf dem Konto \u201e" + b.name + "\u201c aus " + cb.getZeilen()
                + " Zeilen des CSV-Exports. Ein- und Auszahlungen, K\u00e4ufe und Verk\u00e4ufe z\u00e4hlen als Umbuchung (nicht als Einnahme oder Ausgabe; sie stehen in der Karte \u201eZu- und Abfl\u00fcsse\u201c). "
                + "Dividenden, Zinsen und Pr\u00e4mien sind Einnahmen, Geb\u00fchren und Steuern Ausgaben, je in eigenen Kategorien \u201eDepot-Cash: \u2026\u201c.");
            for (java.util.Map.Entry<String, Integer> u : cb.getUnbekannt().entrySet())
              hinweise.add("Depot " + d.getName() + ": " + u.getValue() + " Zeile(n) der Art " + u.getKey()
                  + " kennt das Cockpit nicht; sie stehen unter \u201eNicht zugeordnet\u201c.");
          }
        }
      }

      String text = "Depot " + d.getName() + ": " + r.getAnzahlStaende() + " gespeicherte St\u00e4nde vom "
          + anzeige.format(java.sql.Date.valueOf(r.getErster())) + " bis " + anzeige.format(java.sql.Date.valueOf(r.getLetzter()));
      if (r.getTageInterpoliert() > 0)
        text += "; " + r.getTageInterpoliert() + " Tage dazwischen linear berechnet";
      if (r.getAnzahlRechnerisch() > 0)
        text += "; " + r.getAnzahlRechnerisch() + " St\u00e4nde sind r\u00fcckgerechnet (Nachtrag)";
      text += ". Vor dem ersten Stand ist der Depotwert nicht enthalten.";
      hinweise.add(text);

      long alter = ChronoUnit.DAYS.between(r.getLetzter(), heute);
      if (alter > 7)
        hinweise.add("Achtung: Der letzte Stand von Depot " + d.getName() + " ist vom " + anzeige.format(java.sql.Date.valueOf(r.getLetzter()))
            + " (vor " + alter + " Tagen). Bis heute ist dieser Wert unver\u00e4ndert fortgeschrieben.");
      else if (alter > 0)
        hinweise.add("Depot " + d.getName() + ": letzter Stand vom " + anzeige.format(java.sql.Date.valueOf(r.getLetzter())) + ", bis heute unver\u00e4ndert fortgeschrieben.");
    }
    if (angehaengt > 0)
      hinweise.add("Depotwerte (Papiere) stehen nur in der Verm\u00f6gensentwicklung und der Kontoauswahl. Es sind keine Buchungen, deshalb ver\u00e4ndern sie Einnahmen und Ausgaben nicht.");
    return angehaengt;
  }

  private static boolean salden(StringBuilder sb, boolean first, int konto, String datum, double wert)
  {
    if (!first)
      sb.append(',');
    sb.append("{\"konto\":").append(konto).append(",\"datum\":").append(q(datum)).append(",\"wert\":").append(n(wert)).append('}');
    return false;
  }

  private static Kat wurzel(Kat k, Map<Integer, Kat> kats)
  {
    Kat cur = k;
    for (int i = 0; i < 100 && cur.parent != null; i++)
    {
      Kat p = kats.get(cur.parent);
      if (p == null)
        break;
      cur = p;
    }
    return cur;
  }

  private static String typFuer(KontoType kt)
  {
    if (kt == null)
      return "GIRO";
    switch (kt)
    {
      case SPAR:
      case FESTGELD:
      case BAUSPAR:
      case VERSICHERUNG:
      case SONSTIGE:
        return "SPAR";
      case KREDITKARTE:
        return "KREDITKARTE";
      case DARLEHEN:
        return "DARLEHEN";
      default:
        return "GIRO";
    }
  }

  private static String zweck(Umsatz u) throws java.rmi.RemoteException
  {
    StringBuilder sb = new StringBuilder();
    add(sb, u.getZweck());
    add(sb, u.getZweck2());
    String[] weitere = u.getWeitereVerwendungszwecke();
    if (weitere != null)
    {
      for (String s : weitere)
        add(sb, s);
    }
    return sb.toString();
  }

  private static void add(StringBuilder sb, String s)
  {
    if (s == null)
      return;
    s = s.trim();
    if (s.length() == 0)
      return;
    if (sb.length() > 0)
      sb.append(' ');
    sb.append(s);
  }

  private static String nz(String s)
  {
    return s == null ? "" : s.trim();
  }

  private static String join(List<String> l)
  {
    StringBuilder sb = new StringBuilder();
    for (String s : l)
    {
      if (sb.length() > 0)
        sb.append(", ");
      sb.append(s);
    }
    return sb.toString();
  }

  private static String betragText(double d)
  {
    return String.format(Locale.GERMANY, "%,.2f \u20ac", Double.valueOf(d));
  }

  private static String n(double d)
  {
    return new BigDecimal(d).setScale(2, RoundingMode.HALF_UP).toPlainString();
  }

  private static String q(String s)
  {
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
