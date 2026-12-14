package hibiscus.auswertung.daten;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Test des Einlesens der Depotstaende aus einer Test-Datenbank (H2) mit erfundenen Daten. Die Tabellen haben die Form,
 * die das Depot-Plugin anlegt.
 */
public class DepotLeserTest
{
  private static int fehler = 0;

  private static void pruefe(String was, boolean ok)
  {
    if (!ok)
    {
      ++fehler;
      System.out.println("FEHLER: " + was);
    }
  }

  private static DepotLeser.Abfrage abfrage(final Connection c)
  {
    return new DepotLeser.Abfrage()
    {
      public List<Object[]> zeilen(String sql) throws Exception
      {
        Statement st = c.createStatement();
        try
        {
          ResultSet rs = st.executeQuery(sql);
          ResultSetMetaData md = rs.getMetaData();
          List<Object[]> rows = new ArrayList<Object[]>();
          while (rs.next())
          {
            Object[] row = new Object[md.getColumnCount()];
            for (int i = 0; i < row.length; ++i)
              row[i] = rs.getObject(i + 1);
            rows.add(row);
          }
          return rows;
        }
        finally
        {
          st.close();
        }
      }
    };
  }

  private static void stand(Connection c, String id, int konto, String tag, String abgerufen, String quelle, String waehrung, String summe) throws Exception
  {
    Statement st = c.createStatement();
    st.executeUpdate("insert into hibdepot_stand (id,konto_id,tag,abgerufen,quelle,waehrung,summe,anzahl,ohne_kurs) values ('" + id + "'," + konto
        + ",'" + tag + "','" + abgerufen + "','" + quelle + "','" + waehrung + "'," + summe + ",1,0)");
    st.close();
  }

  public static void main(String[] args) throws Exception
  {
    Class.forName("org.h2.Driver");
    Connection c = DriverManager.getConnection("jdbc:h2:mem:cockpittest;DB_CLOSE_DELAY=-1");
    Statement st = c.createStatement();

    // ohne Tabellen: Fehler, das Cockpit faengt ihn ab
    boolean gefangen = false;
    try
    {
      DepotLeser.lese(abfrage(c));
    }
    catch (Exception e)
    {
      gefangen = true;
    }
    pruefe("Tabelle fehlt: Ausnahme", gefangen);

    // gleiche Spalten wie im Depot-Plugin
    st.executeUpdate("create table hibdepot_stand (id varchar(36) not null, konto_id int not null, tag varchar(10) not null, abgerufen varchar(19) not null, "
        + "bank_zeit varchar(19), quelle varchar(30), waehrung varchar(3), summe decimal(24,6), anzahl int not null, ohne_kurs int not null, primary key (id))");

    List<DepotLeser.Depot> leer = DepotLeser.lese(abfrage(c));
    pruefe("Tabelle leer: keine Depots", leer.size() == 0);

    // Depot 7: vier Tage, am 10.03. zwei Staende (der spaetere Abruf gilt), einer in USD, einer ohne Summe
    stand(c, "a1", 7, "2026-03-05", "2026-03-05 10:00:00", "FinTS", "EUR", "1000.50");
    stand(c, "a2", 7, "2026-03-10", "2026-03-10 09:00:00", "Nachtrag", "EUR", "1100.00");
    stand(c, "a3", 7, "2026-03-10", "2026-03-10 18:00:00", "FinTS", "EUR", "1111.11");
    stand(c, "a4", 7, "2026-03-12", "2026-03-12 08:00:00", "FinTS", "USD", "5000");
    stand(c, "a5", 7, "2026-03-15", "2026-03-15 08:00:00", "Hand", "EUR", "1200");
    st.executeUpdate("insert into hibdepot_stand (id,konto_id,tag,abgerufen,quelle,waehrung,summe,anzahl,ohne_kurs) values ('a6',7,'2026-03-16','2026-03-16 08:00:00','FinTS','EUR',null,0,0)");
    // Platzhalter-Depot -2 mit einem Stand, ohne Namenseintrag
    stand(c, "b1", -2, "2026-04-01", "2026-04-01 12:00:00", "Hand", "EUR", "300");
    // Depot nur mit USD: kommt ohne Staende, also gar nicht vor
    stand(c, "c1", 9, "2026-04-02", "2026-04-02 12:00:00", "FinTS", "USD", "10");

    List<DepotLeser.Depot> ohneNamen = DepotLeser.lese(abfrage(c));
    pruefe("ohne Namenstabelle: 2 Depots", ohneNamen.size() == 2);
    pruefe("sortiert nach Nummer: -2 vor 7", ohneNamen.get(0).getNummer() == -2 && ohneNamen.get(1).getNummer() == 7);
    pruefe("Ersatzname", "Depot 7".equals(ohneNamen.get(1).getName()) && "Depot -2".equals(ohneNamen.get(0).getName()));

    st.executeUpdate("create table hibdepot_depot (id int not null, name varchar(100) not null, bank varchar(60), quelle varchar(20) not null, waehrung varchar(3), erfasst varchar(19), primary key (id))");
    st.executeUpdate("insert into hibdepot_depot values (7,'Testdepot Eins','Testbank','FinTS','EUR','2026-03-01 00:00:00')");
    st.executeUpdate("insert into hibdepot_depot values (9,'Fremddepot','Testbank','FinTS','USD','2026-03-01 00:00:00')");

    List<DepotLeser.Depot> mit = DepotLeser.lese(abfrage(c));
    DepotLeser.Depot d7 = mit.get(1);
    pruefe("Name aus Tabelle", "Testdepot Eins".equals(d7.getName()));
    pruefe("Bank aus Tabelle", "Testbank".equals(d7.getBank()));
    pruefe("Platzhalter bleibt beim Ersatznamen", "Depot -2".equals(mit.get(0).getName()));
    pruefe("Euro-Staende von Depot 7: 3 (ein Tag doppelt, USD und leere Summe raus)", d7.getStaende().size() == 3);
    pruefe("aufsteigend", d7.getStaende().get(0).getTag().equals(LocalDate.parse("2026-03-05"))
        && d7.getStaende().get(1).getTag().equals(LocalDate.parse("2026-03-10"))
        && d7.getStaende().get(2).getTag().equals(LocalDate.parse("2026-03-15")));
    pruefe("Summe erster Stand", Math.abs(d7.getStaende().get(0).getSumme() - 1000.5d) < 0.001);
    pruefe("zweiter Tag: spaeterer Abruf gilt", Math.abs(d7.getStaende().get(1).getSumme() - 1111.11d) < 0.001);
    pruefe("zweiter Tag: nicht mehr als rueckgerechnet", !d7.getStaende().get(1).isRechnerisch());
    pruefe("fremde Waehrung gezaehlt", d7.getAnzahlFremdeWaehrung() == 1 && "USD".equals(d7.getFremdeWaehrung()));
    pruefe("Depot nur mit USD fehlt", mit.size() == 2);

    // ausgeblendete Depots (deaktivierte Hibiscus-Konten) erscheinen nicht
    java.util.Set<Integer> weg = new java.util.HashSet<Integer>();
    weg.add(Integer.valueOf(7));
    List<DepotLeser.Depot> ohne7 = DepotLeser.lese(abfrage(c), weg);
    pruefe("ausgeblendetes Depot 7 fehlt, Platzhalter bleibt", ohne7.size() == 1 && ohne7.get(0).getNummer() == -2);
    pruefe("leere Menge blendet nichts aus", DepotLeser.lese(abfrage(c), new java.util.HashSet<Integer>()).size() == 2);
    pruefe("null blendet nichts aus", DepotLeser.lese(abfrage(c), null).size() == 2);

    // der rueckgerechnete Stand wird als solcher gekennzeichnet, wenn er allein steht
    st.executeUpdate("delete from hibdepot_stand where id = 'a3'");
    List<DepotLeser.Depot> nachtrag = DepotLeser.lese(abfrage(c));
    pruefe("Nachtrag erkannt", nachtrag.get(1).getStaende().get(1).isRechnerisch());

    // Zusammenspiel mit der Reihe
    DepotReihe.Ergebnis r = DepotReihe.berechne(nachtrag.get(1).getStaende(), LocalDate.parse("2026-03-15"));
    pruefe("Reihe aus gelesenen Staenden: Zwischenwert 07.03.", Math.abs(r.getWerte().get(r.getTage().indexOf(LocalDate.parse("2026-03-07"))).doubleValue() - 1040.3d) < 0.01);

    // ---- Bargeld: aeltere Tabelle ohne die Spalte bargeld, dann mit der Spalte (Depot-Plugin ab 0.25)
    DepotLeser.Depot altD7 = mit.get(1);
    pruefe("Tabelle ohne Spalte bargeld: kein getrenntes Bargeld, alles Depot", !altD7.hatBargeld() && altD7.getAnzahlOhneBargeldAngabe() == 3
        && altD7.getBargeldStaende().size() == 3 && altD7.getBargeldStaende().get(0).getSumme() == 0d && Math.abs(altD7.getStaende().get(0).getSumme() - 1000.5d) < 0.001);
    st.executeUpdate("alter table hibdepot_stand add column bargeld decimal(24,6)");
    st.executeUpdate("update hibdepot_stand set bargeld = 0 where id = 'a2'");
    stand(c, "a7", 7, "2026-03-05", "2026-03-05 18:00:00", "FinTS", "EUR", "900");
    st.executeUpdate("update hibdepot_stand set bargeld = 100.25 where id = 'a7'");
    List<DepotLeser.Depot> bar = DepotLeser.lese(abfrage(c));
    DepotLeser.Depot b7 = bar.get(1);
    pruefe("Bargeld: Depot und Bargeld haben dieselben Tage", b7.getStaende().size() == 3 && b7.getBargeldStaende().size() == 3
        && b7.getStaende().get(0).getTag().equals(b7.getBargeldStaende().get(0).getTag()) && b7.getStaende().get(2).getTag().equals(b7.getBargeldStaende().get(2).getTag()));
    pruefe("Bargeld: der spaetere Stand desselben Tages (mit Bargeld) ersetzt den frueheren (ohne) in beiden Reihen",
        Math.abs(b7.getStaende().get(0).getSumme() - 799.75d) < 0.001 && Math.abs(b7.getBargeldStaende().get(0).getSumme() - 100.25d) < 0.001);
    pruefe("Bargeld: Nachtrag mit 0 Bargeld ist ganz Depot, bleibt rechnerisch", Math.abs(b7.getStaende().get(1).getSumme() - 1100d) < 0.001
        && b7.getStaende().get(1).isRechnerisch() && b7.getBargeldStaende().get(1).isRechnerisch() && b7.getBargeldStaende().get(1).getSumme() == 0d);
    pruefe("Bargeld: Stand von Hand ohne Angabe: ganze Summe im Depot, Bargeld 0, gezaehlt", Math.abs(b7.getStaende().get(2).getSumme() - 1200d) < 0.001
        && b7.getBargeldStaende().get(2).getSumme() == 0d && b7.getAnzahlOhneBargeldAngabe() == 1);
    pruefe("Bargeld: Depot 7 hat Bargeld, der Platzhalter ohne Angabe nicht", b7.hatBargeld() && !bar.get(0).hatBargeld() && bar.get(0).getAnzahlOhneBargeldAngabe() == 1);
    // Depot und Bargeld ergeben an jedem Tag die gespeicherte Summe (1000.50 minus 100.25 ist 900; hier gilt der Stand a7 mit 900 am 05.03.)
    List<DepotReihe.Stand> gesamt = new ArrayList<DepotReihe.Stand>();
    gesamt.add(new DepotReihe.Stand(LocalDate.parse("2026-03-05"), 900d, false));
    gesamt.add(new DepotReihe.Stand(LocalDate.parse("2026-03-10"), 1100d, true));
    gesamt.add(new DepotReihe.Stand(LocalDate.parse("2026-03-15"), 1200d, false));
    LocalDate heute = LocalDate.parse("2026-03-20");
    DepotReihe.Ergebnis rg = DepotReihe.berechne(gesamt, heute);
    DepotReihe.Ergebnis rd = DepotReihe.berechne(b7.getStaende(), heute);
    DepotReihe.Ergebnis rb = DepotReihe.berechne(b7.getBargeldStaende(), heute);
    boolean summeGleich = rg.getTage().equals(rd.getTage()) && rg.getTage().equals(rb.getTage());
    for (int i = 0; summeGleich && i < rg.getTage().size(); i++)
      summeGleich &= Math.abs(rg.getWerte().get(i).doubleValue() - rd.getWerte().get(i).doubleValue() - rb.getWerte().get(i).doubleValue()) < 0.011;
    pruefe("Bargeld: Depot plus Bargeld ergeben an jedem Tag die gespeicherte Summe", summeGleich && rg.getTage().size() > 15);
    pruefe("Bargeld: Zwischenwert des Bargelds am 07.03. liegt zwischen 100.25 und 0", rb.getWerte().get(rb.getTage().indexOf(LocalDate.parse("2026-03-07"))).doubleValue() > 0d
        && rb.getWerte().get(rb.getTage().indexOf(LocalDate.parse("2026-03-07"))).doubleValue() < 100.25d);
    // Ein Depot, dessen Staende alle die Angabe "Bargeld 0" haben (nur Papiere), bekommt kein Bargeld-Konto und hat keine Staende ohne Angabe
    stand(c, "d1", 11, "2026-05-01", "2026-05-01 12:00:00", "FinTS", "EUR", "500");
    stand(c, "d2", 11, "2026-05-02", "2026-05-02 12:00:00", "FinTS", "EUR", "510");
    st.executeUpdate("update hibdepot_stand set bargeld = 0 where konto_id = 11");
    DepotLeser.Depot d11 = null;
    for (DepotLeser.Depot dd : DepotLeser.lese(abfrage(c)))
      if (dd.getNummer() == 11)
        d11 = dd;
    pruefe("Bargeld: nur Angaben mit 0 ergeben kein Bargeld-Konto", d11 != null && !d11.hatBargeld() && d11.getAnzahlOhneBargeldAngabe() == 0
        && d11.getStaende().size() == 2 && Math.abs(d11.getStaende().get(1).getSumme() - 510d) < 0.001);
    // Kontonummern: eigene Bereiche, nichts doppelt, kein Konto von Hibiscus
    java.util.Set<Integer> nummern = new java.util.HashSet<Integer>();
    int[] depots = { 0, 7, 12, -1, -2, -3 };
    boolean frei = true;
    for (int dn : depots)
    {
      frei &= nummern.add(Integer.valueOf(DepotLeser.kontoNummer(dn, false)));
      frei &= nummern.add(Integer.valueOf(DepotLeser.kontoNummer(dn, true)));
    }
    pruefe("Bargeld: Kontonummern von Depot und Bargeld sind verschieden und liegen ueber 1000000", frei && nummern.size() == 12
        && DepotLeser.kontoNummer(7, false) == 1000007 && DepotLeser.kontoNummer(7, true) == 2000007
        && DepotLeser.kontoNummer(-2, false) == 1500002 && DepotLeser.kontoNummer(-2, true) == 2500002);

    pruefe("Cash: das Konto fuer das Cash eines Depots heisst \"<Depot> Cash\"", "Trade Republic Cash".equals(DepotLeser.cashKontoName("Trade Republic"))
        && "Interactive Brokers Cash".equals(DepotLeser.cashKontoName("Interactive Brokers")) && "Bitpanda Cash".equals(DepotLeser.cashKontoName("Bitpanda")));

    st.close();
    c.close();
    System.out.println(fehler == 0 ? "DepotLeserTest: alles in Ordnung" : "DepotLeserTest: " + fehler + " Fehler");
    if (fehler > 0)
      System.exit(1);
  }
}
