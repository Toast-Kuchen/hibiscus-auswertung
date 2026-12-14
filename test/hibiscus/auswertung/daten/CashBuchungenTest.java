package hibiscus.auswertung.daten;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Test der Cash-Buchungen: Einlesen der CSV-Zeilen des Depot-Plugins aus einer Test-Datenbank (H2) und ihre Einordnung.
 * Alle Daten sind erfunden (Beispielnamen, Beispielbetraege, Tage im Jahr 2030).
 */
public class CashBuchungenTest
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

  private static int lfd = 0;

  private static void zeile(Connection c, int konto, String tag, String zeit, String art, String name, String betrag, String gebuehr, String steuer) throws Exception
  {
    PreparedStatement ps = c.prepareStatement("insert into hibdepot_csv_buchung (id,konto_id,transaktion,tag,zeit,kategorie,art,name,betrag,gebuehr,steuer) values (?,?,?,?,?,?,?,?,?,?,?)");
    ps.setString(1, "id" + (++lfd));
    ps.setInt(2, konto);
    ps.setString(3, "t" + lfd);
    ps.setString(4, tag);
    ps.setString(5, zeit);
    ps.setString(6, "CASH");
    ps.setString(7, art);
    ps.setString(8, name);
    ps.setBigDecimal(9, betrag == null ? null : new java.math.BigDecimal(betrag));
    ps.setBigDecimal(10, gebuehr == null ? null : new java.math.BigDecimal(gebuehr));
    ps.setBigDecimal(11, steuer == null ? null : new java.math.BigDecimal(steuer));
    ps.executeUpdate();
    ps.close();
  }

  public static void main(String[] args) throws Exception
  {
    Connection c = DriverManager.getConnection("jdbc:h2:mem:cashtest;DB_CLOSE_DELAY=-1");
    Statement st = c.createStatement();
    // Form der Tabelle wie im Depot-Plugin
    st.execute("create table hibdepot_csv_buchung (id varchar(36) not null, konto_id int not null, transaktion varchar(200) not null, tag varchar(10) not null, "
        + "zeit varchar(30), kategorie varchar(20), art varchar(40), klasse varchar(20), name varchar(255), symbol varchar(60), schluessel varchar(12), "
        + "stueck decimal(28,10), kurs decimal(28,10), einstand decimal(24,6), betrag decimal(24,6), gebuehr decimal(24,6), steuer decimal(24,6), primary key (id))");

    // Trade Republic (Nummer -2), erfundene Zeilen in zufaelliger Reihenfolge der Eingabe
    zeile(c, -2, "2030-03-05", "2030-03-05T10:00:00", "BUY", "Beispiel Aktie", "-300.00", "-1.00", null);
    zeile(c, -2, "2030-03-01", "2030-03-01T09:00:00", "TRANSFER_INBOUND", null, "1000.00", null, null);
    zeile(c, -2, "2030-03-20", "2030-03-20T09:00:00", "DIVIDEND", "Beispiel Aktie", "10.00", null, "-2.60");
    zeile(c, -2, "2030-03-31", "2030-03-31T09:00:00", "INTEREST_PAYMENT", null, "2.50", null, null);
    zeile(c, -2, "2030-04-02", "2030-04-02T09:00:00", "REFERRAL", null, "15.00", null, null);
    zeile(c, -2, "2030-04-03", "2030-04-03T09:00:00", "TAX_OPTIMIZATION", null, "4.00", null, null);
    zeile(c, -2, "2030-04-04", "2030-04-04T09:00:00", "SELL", "Beispiel Aktie", "150.00", "-1.00", "-3.00");
    zeile(c, -2, "2030-04-05", "2030-04-05T09:00:00", "TRANSFER_OUTBOUND", null, "-100.00", null, null);
    zeile(c, -2, "2030-04-06", "2030-04-06T09:00:00", "CARD_TRANSACTION", null, "-20.00", null, null);
    zeile(c, -2, "2030-04-07", "2030-04-07T09:00:00", "FREE_RECEIPT", "Beispiel Krypto", null, null, null);
    zeile(c, -2, "2030-04-08", "2030-04-08T09:00:00", "CARD_REFUND", null, "5.00", null, null);
    // Bitpanda (Nummer -3)
    zeile(c, -3, "2030-05-01", "2030-05-01T09:00:00", "DEPOSIT", null, "500.00", null, null);
    zeile(c, -3, "2030-05-02", "2030-05-02T09:00:00", "BUY", "Beispiel Coin", "-200.00", null, null);
    zeile(c, -3, "2030-05-03", "2030-05-03T09:00:00", "REWARD", "Beispiel Coin", null, null, null);
    zeile(c, -3, "2030-05-03", "2030-05-03T10:00:00", "REWARD", "Beispiel Coin", "0.00", "0.00", "0.00");
    zeile(c, -3, "2030-05-04", "2030-05-04T09:00:00", "WITHDRAWAL", null, "-50.00", null, null);
    st.close();

    CashBuchungen.Ergebnis tr = CashBuchungen.lese(abfrage(c), -2, "Beispiel Depot");
    List<CashBuchungen.Eintrag> l = tr.getEintraege();
    pruefe("Trade Republic: elf Zeilen gelesen", tr.getZeilen() == 11);
    // Erwartet: Einzahlung, Kauf, Kauf-Gebuehr, Dividende, Dividenden-Steuer, Zinsen, Praemie, Steuerausgleich, Verkauf, Verkaufs-Gebuehr, Verkaufs-Steuer,
    //           Auszahlung, Karte, Karten-Erstattung = 14 Buchungen (die Einlieferung ohne Betrag fehlt)
    pruefe("Trade Republic: 14 Buchungen, die Einlieferung ohne Geld ergibt keine", l.size() == 14);
    pruefe("Reihenfolge nach Tag: Einzahlung am 1.3. zuerst, Erstattung am 8.4. zuletzt", l.get(0).getTag().equals(LocalDate.parse("2030-03-01"))
        && l.get(13).getTag().equals(LocalDate.parse("2030-04-08")));

    CashBuchungen.Eintrag ein = l.get(0);
    pruefe("Einzahlung ist Umbuchung mit Art EINZAHLUNG, plus 1000, Empfaenger ist das Depot", ein.istUmbuchung() && CashBuchungen.EINZAHLUNG.equals(ein.getArt())
        && ein.getBetrag() == 1000d && "Beispiel Depot".equals(ein.getEmpfaenger()) && "Einzahlung".equals(ein.getZweck()));
    CashBuchungen.Eintrag kauf = l.get(1);
    pruefe("Kauf ist Umbuchung KAUF, minus 300, Empfaenger ist das Papier", kauf.istUmbuchung() && CashBuchungen.KAUF.equals(kauf.getArt())
        && kauf.getBetrag() == -300d && "Beispiel Aktie".equals(kauf.getEmpfaenger()));
    CashBuchungen.Eintrag kg = l.get(2);
    pruefe("Gebuehr des Kaufs ist eine eigene Buchung in Gebuehren, minus 1", !kg.istUmbuchung() && kg.getKategorie() == CashBuchungen.KAT_GEBUEHREN
        && kg.getBetrag() == -1d && kg.getArt() == null && kg.getZweck().startsWith("Geb") && kg.getZweck().contains("Kauf"));
    CashBuchungen.Eintrag div = l.get(3);
    pruefe("Dividende ist Einnahme in Dividenden, plus 10 (brutto)", !div.istUmbuchung() && div.getKategorie() == CashBuchungen.KAT_DIVIDENDEN && div.getBetrag() == 10d);
    CashBuchungen.Eintrag divSt = l.get(4);
    pruefe("Steuer der Dividende ist eine eigene Buchung in Steuern, minus 2,60", divSt.getKategorie() == CashBuchungen.KAT_STEUERN && Math.abs(divSt.getBetrag() + 2.6d) < 1e-9);
    pruefe("Zinsen in Zinsen, Praemie in Praemien, Steuerausgleich in Steuern",
        l.get(5).getKategorie() == CashBuchungen.KAT_ZINSEN && l.get(6).getKategorie() == CashBuchungen.KAT_PRAEMIEN
        && l.get(7).getKategorie() == CashBuchungen.KAT_STEUERN && l.get(7).getBetrag() == 4d);
    CashBuchungen.Eintrag verk = l.get(8);
    pruefe("Verkauf ist Umbuchung VERKAUF, plus 150; Gebuehr und Steuer stehen daneben",
        verk.istUmbuchung() && CashBuchungen.VERKAUF.equals(verk.getArt()) && verk.getBetrag() == 150d
        && l.get(9).getKategorie() == CashBuchungen.KAT_GEBUEHREN && l.get(10).getKategorie() == CashBuchungen.KAT_STEUERN && l.get(10).getBetrag() == -3d);
    CashBuchungen.Eintrag aus = l.get(11);
    pruefe("Auszahlung (TRANSFER_OUTBOUND) ist Umbuchung AUSZAHLUNG, minus 100", aus.istUmbuchung() && CashBuchungen.AUSZAHLUNG.equals(aus.getArt()) && aus.getBetrag() == -100d);
    pruefe("Unbekannte Art mit Betrag: Nicht zugeordnet nach Vorzeichen (Ausgabe -2, Einnahme -1), nichts geraten",
        l.get(12).getKategorie() == CashBuchungen.KAT_OHNE_A && l.get(13).getKategorie() == CashBuchungen.KAT_OHNE_E && !l.get(12).istUmbuchung());
    pruefe("Die unbekannten Arten sind gezaehlt: CARD_TRANSACTION 1, CARD_REFUND 1, keine andere", tr.getUnbekannt().size() == 2
        && Integer.valueOf(1).equals(tr.getUnbekannt().get("CARD_TRANSACTION")) && Integer.valueOf(1).equals(tr.getUnbekannt().get("CARD_REFUND")));

    // Summe aller Buchungen ist die Geldwirkung der Zeilen (Betrag plus Gebuehr plus Steuer): 1000-301+7.4+2.5+15+4+146-100-20+5
    double summe = 0d;
    for (CashBuchungen.Eintrag e : l)
      summe += e.getBetrag();
    pruefe("Summe der Buchungen = Geldwirkung der Zeilen (758,90)", Math.abs(summe - 758.9d) < 1e-9);
    // Dividende 10-2.6=7.4, Verkauf 150-1-3=146, Kauf -301

    CashBuchungen.Ergebnis bp = CashBuchungen.lese(abfrage(c), -3, "Beispiel Broker");
    List<CashBuchungen.Eintrag> b = bp.getEintraege();
    pruefe("Bitpanda: fuenf Zeilen, drei Buchungen (die Belohnungen ohne Geld und mit Betrag 0 fehlen)", bp.getZeilen() == 5 && b.size() == 3 && bp.getUnbekannt().isEmpty());
    pruefe("Bitpanda: Einzahlung, Kauf, Auszahlung als Umbuchungen", b.get(0).istUmbuchung() && CashBuchungen.EINZAHLUNG.equals(b.get(0).getArt())
        && b.get(1).istUmbuchung() && CashBuchungen.KAUF.equals(b.get(1).getArt()) && b.get(1).getBetrag() == -200d
        && b.get(2).istUmbuchung() && CashBuchungen.AUSZAHLUNG.equals(b.get(2).getArt()) && b.get(2).getBetrag() == -50d);

    CashBuchungen.Ergebnis leer = CashBuchungen.lese(abfrage(c), 7, "Ohne Zeilen");
    pruefe("Ein Depot ohne Zeilen hat keine Buchungen", leer.getEintraege().isEmpty() && leer.getZeilen() == 0);

    // Fehlt die Tabelle (Depot-Plugin vor 0.19), meldet das Einlesen den Fehler; der Aufrufer faengt ihn
    Statement st2 = c.createStatement();
    st2.execute("alter table hibdepot_csv_buchung rename to hibdepot_csv_alt");
    st2.close();
    boolean geworfen = false;
    try
    {
      CashBuchungen.lese(abfrage(c), -2, "x");
    }
    catch (Exception e)
    {
      geworfen = true;
    }
    pruefe("Ohne die Tabelle der CSV-Zeilen kommt ein Fehler, kein leeres Ergebnis", geworfen);

    // Namen und Arten der eigenen Kategorien
    boolean ok = true;
    for (int id : CashBuchungen.KATEGORIEN)
      ok &= CashBuchungen.kategorieName(id) != null && CashBuchungen.kategorieName(id).startsWith("Depot-Cash: ") && CashBuchungen.kategorieArt(id) != null;
    pruefe("Alle eigenen Kategorien haben Name und Art; Dividenden, Zinsen, Praemien sind Einnahmen, Gebuehren und Steuern Ausgaben",
        ok && "E".equals(CashBuchungen.kategorieArt(CashBuchungen.KAT_DIVIDENDEN)) && "E".equals(CashBuchungen.kategorieArt(CashBuchungen.KAT_ZINSEN))
        && "E".equals(CashBuchungen.kategorieArt(CashBuchungen.KAT_PRAEMIEN)) && "A".equals(CashBuchungen.kategorieArt(CashBuchungen.KAT_GEBUEHREN))
        && "A".equals(CashBuchungen.kategorieArt(CashBuchungen.KAT_STEUERN)));
    pruefe("Fremde Nummern (Nicht zugeordnet, Hibiscus-Kategorien) haben hier keinen Namen", CashBuchungen.kategorieName(CashBuchungen.KAT_OHNE_E) == null
        && CashBuchungen.kategorieName(5) == null && CashBuchungen.kategorieArt(-2) == null);

    c.close();
    System.out.println(fehler == 0 ? "CashBuchungenTest: alles in Ordnung" : "CashBuchungenTest: " + fehler + " Fehler");
    if (fehler > 0)
      System.exit(1);
  }
}
