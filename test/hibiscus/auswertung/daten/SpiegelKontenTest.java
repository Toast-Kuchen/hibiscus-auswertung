package hibiscus.auswertung.daten;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Test: Konten, in die das Depot-Plugin Werte schreibt, werden aus der Tabelle des Depot-Plugins gelesen; ohne Tabelle gibt es keine.
 * Alle Daten sind erfunden.
 */
public class SpiegelKontenTest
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

  public static void main(String[] args) throws Exception
  {
    Connection c = DriverManager.getConnection("jdbc:h2:mem:cpspiegel;DB_CLOSE_DELAY=-1");
    pruefe("ohne Tabelle: keine Spiegel-Konten", SpiegelKonten.lese(abfrage(c)).isEmpty());

    Statement st = c.createStatement();
    st.execute("create table hibdepot_spiegel (depot_id int not null, art varchar(5) not null, konto_id int not null, primary key (depot_id, art))");
    pruefe("leere Tabelle: keine Spiegel-Konten", SpiegelKonten.lese(abfrage(c)).isEmpty());
    st.execute("insert into hibdepot_spiegel values (-1, 'CASH', 12)");
    st.execute("insert into hibdepot_spiegel values (-1, 'DEPOT', 13)");
    st.execute("insert into hibdepot_spiegel values (-2, 'CASH', 21)");
    st.close();

    Set<Integer> s = SpiegelKonten.lese(abfrage(c));
    pruefe("drei Spiegel-Konten gelesen", s.equals(new HashSet<Integer>(Arrays.asList(12, 13, 21))));
    pruefe("ein anderes Konto ist keins", !s.contains(Integer.valueOf(1)));

    pruefe("Abfrage scheitert: leer statt Fehler", SpiegelKonten.lese(new DepotLeser.Abfrage()
    {
      public List<Object[]> zeilen(String sql) throws Exception
      {
        throw new Exception("Tabelle nicht gefunden");
      }
    }).isEmpty());
    pruefe("Nullwert wird uebergangen", SpiegelKonten.lese(new DepotLeser.Abfrage()
    {
      public List<Object[]> zeilen(String sql) throws Exception
      {
        List<Object[]> l = new ArrayList<Object[]>();
        l.add(new Object[] {null});
        l.add(new Object[] {Integer.valueOf(7)});
        return l;
      }
    }).equals(new HashSet<Integer>(Arrays.asList(7))));

    c.close();
    if (fehler > 0)
    {
      System.out.println(fehler + " Fehler");
      System.exit(1);
    }
    System.out.println("SpiegelKontenTest: alles in Ordnung");
  }
}
