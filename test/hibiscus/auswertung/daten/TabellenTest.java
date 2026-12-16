package hibiscus.auswertung.daten;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Test: Die Tabellen des Depot-Plugins werden nur gelesen, wenn es sie gibt. Ein gescheiterter SQL-Befehl waere ein Eintrag im Fehlerprotokoll
 * von Jameica und wuerde die automatische Sicherung beim Beenden verhindern; der Test zaehlt deshalb die gescheiterten Befehle (soll: 0).
 * Alle Daten sind erfunden.
 */
public class TabellenTest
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

  /** Eine Abfrage auf H2, die mitzaehlt, wie viele Befehle gescheitert sind, und alle Befehle merkt. */
  private static class Zaehlend implements DepotLeser.Abfrage
  {
    final Connection c;
    int gescheitert = 0;
    final List<String> befehle = new ArrayList<String>();

    Zaehlend(Connection c)
    {
      this.c = c;
    }

    public List<Object[]> zeilen(String sql) throws Exception
    {
      this.befehle.add(sql);
      Statement st = this.c.createStatement();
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
      catch (Exception e)
      {
        ++this.gescheitert;
        throw e;
      }
      finally
      {
        st.close();
      }
    }
  }

  public static void main(String[] args) throws Exception
  {
    Connection c = DriverManager.getConnection("jdbc:h2:mem:catabellen;DB_CLOSE_DELAY=-1");

    // Leere Datenbank: nichts da, und beim Lesen scheitert kein Befehl.
    Zaehlend z = new Zaehlend(c);
    pruefe("leer: Tabelle nicht da", !Tabellen.tabelleDa(z, "hibdepot_spiegel"));
    pruefe("leer: Spalte nicht da", !Tabellen.spalteDa(z, "hibdepot_stand", "bargeld"));
    pruefe("leer: Spiegel-Konten leer", SpiegelKonten.lese(z).isEmpty());
    boolean geworfen = false;
    try
    {
      DepotLeser.lese(z, null);
    }
    catch (Exception e)
    {
      geworfen = true;
    }
    pruefe("leer: Depotstaende melden fehlende Tabelle (Ausnahme wie bisher)", geworfen);
    boolean geworfen2 = false;
    try
    {
      CashBuchungen.lese(z, 7, "Beispiel Depot");
    }
    catch (Exception e)
    {
      geworfen2 = true;
    }
    pruefe("leer: Cash-Buchungen melden fehlende Tabelle (Ausnahme wie bisher)", geworfen2);
    pruefe("leer: kein einziger Befehl ist gescheitert", z.gescheitert == 0);
    boolean spiegelGelesen = false;
    for (String b : z.befehle)
      if (b.contains("from hibdepot_spiegel") || b.contains("from hibdepot_stand") || b.contains("from hibdepot_csv_buchung"))
        spiegelGelesen = true;
    pruefe("leer: die Tabellen wurden gar nicht erst abgefragt", !spiegelGelesen);

    // Alte Tabelle der Staende ohne Spalte bargeld, ohne Tabelle der Depots, ohne Spiegel: kein Befehl scheitert.
    Statement st = c.createStatement();
    st.execute("create table hibdepot_stand (id varchar(36) not null, konto_id int not null, tag varchar(10) not null, abgerufen varchar(19) not null, "
        + "bank_zeit varchar(19), quelle varchar(30), waehrung varchar(3), summe decimal(24,6), anzahl int not null, ohne_kurs int not null, "
        + "primary key (id))");
    st.execute("insert into hibdepot_stand values ('a', 7, '2030-05-01', '2030-05-01 10:00:00', null, 'FinTS', 'EUR', 100.00, 1, 0)");
    z = new Zaehlend(c);
    pruefe("alt: Tabelle da", Tabellen.tabelleDa(z, "hibdepot_stand"));
    pruefe("alt: Spalte bargeld nicht da", !Tabellen.spalteDa(z, "hibdepot_stand", "bargeld"));
    pruefe("alt: Spalte summe da", Tabellen.spalteDa(z, "hibdepot_stand", "summe"));
    List<DepotLeser.Depot> depots = DepotLeser.lese(z, null);
    pruefe("alt: ein Depot gelesen", depots.size() == 1);
    pruefe("alt: kein einziger Befehl ist gescheitert", z.gescheitert == 0);

    // Neue Tabellen: alles da, Schreibweise egal.
    st.execute("drop table hibdepot_stand");
    st.execute("create table hibdepot_stand (id varchar(36) not null, konto_id int not null, tag varchar(10) not null, abgerufen varchar(19) not null, "
        + "bank_zeit varchar(19), quelle varchar(30), waehrung varchar(3), summe decimal(24,6), anzahl int not null, ohne_kurs int not null, "
        + "bargeld decimal(24,6), primary key (id))");
    st.execute("create table hibdepot_depot (id int not null, name varchar(100) not null, bank varchar(60), quelle varchar(20) not null, "
        + "waehrung varchar(3), erfasst varchar(19), primary key (id))");
    st.execute("create table hibdepot_spiegel (depot_id int not null, art varchar(5) not null, konto_id int not null, primary key (depot_id, art))");
    st.execute("create table hibdepot_csv_buchung (id varchar(36) not null, konto_id int not null, transaktion varchar(200) not null, tag varchar(10) not null, "
        + "zeit varchar(19), art varchar(40), name varchar(255), betrag decimal(24,6), gebuehr decimal(24,6), steuer decimal(24,6), primary key (id))");
    st.execute("insert into hibdepot_stand values ('a', 7, '2030-05-01', '2030-05-01 10:00:00', null, 'FinTS', 'EUR', 100.00, 1, 0, 25.00)");
    st.execute("insert into hibdepot_depot values (7, 'Beispiel Depot', 'Beispielbank', 'FinTS', 'EUR', null)");
    st.execute("insert into hibdepot_spiegel values (7, 'CASH', 3)");
    st.close();
    z = new Zaehlend(c);
    pruefe("neu: Tabelle da (klein geschrieben)", Tabellen.tabelleDa(z, "hibdepot_spiegel"));
    pruefe("neu: Tabelle da (gross geschrieben)", Tabellen.tabelleDa(z, "HIBDEPOT_SPIEGEL"));
    pruefe("neu: Spalte bargeld da", Tabellen.spalteDa(z, "hibdepot_stand", "bargeld"));
    pruefe("neu: andere Tabelle nicht da", !Tabellen.tabelleDa(z, "hibdepot_gibtsnicht"));
    pruefe("neu: andere Spalte nicht da", !Tabellen.spalteDa(z, "hibdepot_stand", "gibtsnicht"));
    pruefe("neu: Spiegel-Konto gelesen", SpiegelKonten.lese(z).contains(3));
    depots = DepotLeser.lese(z, null);
    pruefe("neu: Depot mit Namen gelesen", depots.size() == 1 && "Beispiel Depot".equals(depots.get(0).getName()));
    pruefe("neu: leere Tabelle der Cash-Buchungen liest ohne Fehler", CashBuchungen.lese(z, 7, "Beispiel Depot").getEintraege().isEmpty());
    pruefe("neu: kein einziger Befehl ist gescheitert", z.gescheitert == 0);

    // Nicht entscheidbar: dann gilt die Tabelle als da (es wird gelesen wie bisher).
    DepotLeser.Abfrage kaputt = new DepotLeser.Abfrage()
    {
      public List<Object[]> zeilen(String sql) throws Exception
      {
        throw new Exception("keine Antwort");
      }
    };
    pruefe("Abfrage scheitert: Tabelle gilt als da", Tabellen.tabelleDa(kaputt, "hibdepot_spiegel"));
    pruefe("Abfrage scheitert: Spalte gilt als da", Tabellen.spalteDa(kaputt, "hibdepot_stand", "bargeld"));
    DepotLeser.Abfrage mehrdeutig = new DepotLeser.Abfrage()
    {
      public List<Object[]> zeilen(String sql) throws Exception
      {
        List<Object[]> l = new ArrayList<Object[]>();
        l.add(new Object[] {Integer.valueOf(0)});
        l.add(new Object[] {Integer.valueOf(0)});
        return l;
      }
    };
    pruefe("mehrere Zeilen: nicht entscheidbar, Tabelle gilt als da", Tabellen.tabelleDa(mehrdeutig, "hibdepot_spiegel"));
    DepotLeser.Abfrage keineZahl = new DepotLeser.Abfrage()
    {
      public List<Object[]> zeilen(String sql) throws Exception
      {
        List<Object[]> l = new ArrayList<Object[]>();
        l.add(new Object[] {"x"});
        return l;
      }
    };
    pruefe("keine Zahl: nicht entscheidbar, Tabelle gilt als da", Tabellen.tabelleDa(keineZahl, "hibdepot_spiegel"));
    DepotLeser.Abfrage leer = new DepotLeser.Abfrage()
    {
      public List<Object[]> zeilen(String sql) throws Exception
      {
        return new ArrayList<Object[]>();
      }
    };
    pruefe("keine Zeile: nicht entscheidbar, Tabelle gilt als da", Tabellen.tabelleDa(leer, "hibdepot_spiegel"));

    // Schlechte Namen werden nie in einen Befehl eingebaut.
    Zaehlend z2 = new Zaehlend(c);
    pruefe("Name mit Sonderzeichen: gilt als da", Tabellen.tabelleDa(z2, "a'; drop table x; --"));
    pruefe("Name null: gilt als da", Tabellen.tabelleDa(z2, null));
    pruefe("Spalte mit Sonderzeichen: gilt als da", Tabellen.spalteDa(z2, "hibdepot_stand", "x y"));
    pruefe("Sonderzeichen: kein Befehl abgeschickt", z2.befehle.isEmpty());

    c.close();
    if (fehler > 0)
    {
      System.out.println(fehler + " Fehler.");
      System.exit(1);
    }
    System.out.println("TabellenTest: alle Pruefungen bestanden.");
  }
}
