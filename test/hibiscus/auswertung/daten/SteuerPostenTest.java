package hibiscus.auswertung.daten;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Test: Die Zuordnung der Kategorien zu Steuer-Posten wird nur gelesen, wenn es die Tabellen des Steuer-Plugins gibt, und die
 * Entscheidungen und Posten werden wie im Steuer-Plugin von oben nach unten vererbt. Ein gescheiterter SQL-Befehl waere ein Eintrag im
 * Fehlerprotokoll von Jameica und wuerde die automatische Sicherung beim Beenden verhindern; der Test zaehlt deshalb die gescheiterten
 * Befehle (soll: 0). Alle Daten sind erfunden (Platzhalternamen).
 */
public class SteuerPostenTest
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

  private static class Zaehlend implements DepotLeser.Abfrage
  {
    final Connection c;
    int gescheitert = 0;

    Zaehlend(Connection c)
    {
      this.c = c;
    }

    public List<Object[]> zeilen(String sql) throws Exception
    {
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

  private static Map<Integer, Integer> m(int... kv)
  {
    Map<Integer, Integer> r = new HashMap<Integer, Integer>();
    for (int i = 0; i < kv.length; i += 2)
      r.put(Integer.valueOf(kv[i]), kv[i + 1] < 0 ? null : Integer.valueOf(kv[i + 1]));
    return r;
  }

  public static void main(String[] args) throws Exception
  {
    // 1. Reine Rechnung der Vererbung
    Map<Integer, Integer> eltern = m(1, -1, 2, 1, 3, 2, 4, 1, 5, -1, 6, 99);
    Map<Integer, String> est = new HashMap<Integer, String>();
    Map<Integer, String> posten = new HashMap<Integer, String>();
    est.put(1, "J");
    est.put(4, "N");
    posten.put(1, "Rubrik A: Posten A");
    posten.put(3, "Rubrik B: Posten B");
    Map<Integer, SteuerPosten.Info> r = SteuerPosten.berechne(eltern, est, posten);
    pruefe("Wurzel mit Entscheidung zaehlt", r.get(1).est && "Rubrik A: Posten A".equals(r.get(1).posten));
    pruefe("Unterkategorie erbt Entscheidung und Posten", r.get(2).est && "Rubrik A: Posten A".equals(r.get(2).posten));
    pruefe("tiefere Unterkategorie: eigener Posten, geerbte Entscheidung", r.get(3).est && "Rubrik B: Posten B".equals(r.get(3).posten));
    pruefe("eigenes Nein ueberschreibt das Ja der Oberkategorie, Posten bleibt geerbt", !r.get(4).est && "Rubrik A: Posten A".equals(r.get(4).posten));
    pruefe("Kategorie ohne alles: zaehlt nicht, kein Posten", !r.get(5).est && r.get(5).posten == null);
    pruefe("Oberkategorie, die es nicht gibt: oberste Ebene", !r.get(6).est && r.get(6).posten == null);
    pruefe("genau die uebergebenen Kategorien", r.size() == 6);

    // Kreis in den Daten darf nicht haengen bleiben
    Map<Integer, SteuerPosten.Info> kreis = SteuerPosten.berechne(m(1, 2, 2, 1), new HashMap<Integer, String>(), new HashMap<Integer, String>());
    pruefe("Kreis in den Daten endet", kreis.size() == 2 && !kreis.get(1).est);

    // 2. Aus der Datenbank
    Connection c = DriverManager.getConnection("jdbc:h2:mem:cpsteuer;DB_CLOSE_DELAY=-1");
    Zaehlend z = new Zaehlend(c);
    pruefe("ohne Tabellen: leer", SteuerPosten.lese(z).isEmpty());
    pruefe("ohne Tabellen: kein gescheiterter Befehl", z.gescheitert == 0);

    Statement st = c.createStatement();
    st.execute("create table hibsteuer_posten (id varchar(36) not null, rubrik varchar(100), name varchar(150) not null, sort int, primary key (id))");
    pruefe("nur eine Tabelle: leer", SteuerPosten.lese(z).isEmpty());
    st.execute("create table hibsteuer_kategorie (kat_id int not null, name varchar(150), eltern_id int, typ int, est varchar(1), posten_id varchar(36), neu int, geloescht int, erfasst varchar(19), primary key (kat_id))");
    pruefe("leere Tabellen: leer", SteuerPosten.lese(z).isEmpty());
    st.execute("insert into hibsteuer_posten values ('p1', 'Rubrik A', 'Posten A', 1)");
    st.execute("insert into hibsteuer_posten values ('p2', '', 'Posten ohne Rubrik', 2)");
    st.execute("insert into hibsteuer_kategorie values (10, 'Kategorie A', null, 0, 'J', 'p1', 0, 0, null)");
    st.execute("insert into hibsteuer_kategorie values (11, 'Kategorie B', 10, 0, null, null, 0, 0, null)");
    st.execute("insert into hibsteuer_kategorie values (12, 'Kategorie C', 10, 0, 'N', 'p2', 0, 0, null)");
    st.execute("insert into hibsteuer_kategorie values (13, 'Kategorie D', null, 0, null, 'unbekannt', 0, 0, null)");
    st.close();
    Map<Integer, SteuerPosten.Info> d = SteuerPosten.lese(z);
    pruefe("vier Kategorien gelesen", d.size() == 4);
    pruefe("Kategorie A zaehlt, Posten mit Rubrik", d.get(10).est && "Rubrik A: Posten A".equals(d.get(10).posten));
    pruefe("Kategorie B erbt", d.get(11).est && "Rubrik A: Posten A".equals(d.get(11).posten));
    pruefe("Kategorie C: Nein, eigener Posten ohne Rubrik", !d.get(12).est && "Posten ohne Rubrik".equals(d.get(12).posten));
    pruefe("Kategorie D: Posten gibt es nicht, also keiner", !d.get(13).est && d.get(13).posten == null);
    pruefe("mit Tabellen: kein gescheiterter Befehl", z.gescheitert == 0);

    // Alte Version des Steuer-Plugins ohne die Spalte est: leer, ohne dass ein Befehl scheitert
    Statement s2 = c.createStatement();
    s2.execute("alter table hibsteuer_kategorie drop column est");
    s2.close();
    pruefe("Spalte fehlt: leer", SteuerPosten.lese(z).isEmpty());
    pruefe("Spalte fehlt: kein gescheiterter Befehl", z.gescheitert == 0);

    pruefe("Abfrage scheitert: leer statt Fehler", SteuerPosten.lese(new DepotLeser.Abfrage()
    {
      public List<Object[]> zeilen(String sql) throws Exception
      {
        throw new Exception("Tabelle nicht gefunden");
      }
    }).isEmpty());

    c.close();
    if (fehler > 0)
    {
      System.out.println(fehler + " Fehler");
      System.exit(1);
    }
    System.out.println("SteuerPostenTest: alles in Ordnung");
  }
}
