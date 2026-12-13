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

    st.close();
    c.close();
    System.out.println(fehler == 0 ? "DepotLeserTest: alles in Ordnung" : "DepotLeserTest: " + fehler + " Fehler");
    if (fehler > 0)
      System.exit(1);
  }
}
