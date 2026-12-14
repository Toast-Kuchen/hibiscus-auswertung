package hibiscus.auswertung.daten;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Test der Tagesreihe eines Depots mit erfundenen Daten.
 */
public class DepotReiheTest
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

  private static LocalDate t(String s)
  {
    return LocalDate.parse(s);
  }

  private static double wert(DepotReihe.Ergebnis e, String tag)
  {
    int i = e.getTage().indexOf(t(tag));
    if (i < 0)
      throw new IllegalStateException("Tag fehlt: " + tag);
    return e.getWerte().get(i).doubleValue();
  }

  private static boolean gleich(double a, double b)
  {
    return Math.abs(a - b) < 0.0051;
  }

  public static void main(String[] args) throws Exception
  {
    // leer ergibt nichts
    pruefe("leer: null", DepotReihe.berechne(new ArrayList<DepotReihe.Stand>(), t("2026-03-20")) == null);
    pruefe("null: null", DepotReihe.berechne(null, t("2026-03-20")) == null);

    // drei erfundene Staende, einer davon rueckgerechnet
    List<DepotReihe.Stand> l = new ArrayList<DepotReihe.Stand>();
    l.add(new DepotReihe.Stand(t("2026-03-01"), 1000d, true));
    l.add(new DepotReihe.Stand(t("2026-03-11"), 2000d, false));
    l.add(new DepotReihe.Stand(t("2026-03-13"), 2040d, false));
    DepotReihe.Ergebnis e = DepotReihe.berechne(l, t("2026-03-20"));

    pruefe("Beginn: Tag vor dem ersten Stand", e.getTage().get(0).equals(t("2026-02-28")));
    pruefe("Beginn: Wert 0", gleich(e.getWerte().get(0).doubleValue(), 0d));
    pruefe("erster Stand", gleich(wert(e, "2026-03-01"), 1000d));
    pruefe("Mitte zwischen 1. und 11.: halber Weg", gleich(wert(e, "2026-03-06"), 1500d));
    pruefe("ein Tag nach dem ersten Stand", gleich(wert(e, "2026-03-02"), 1100d));
    pruefe("zweiter Stand", gleich(wert(e, "2026-03-11"), 2000d));
    pruefe("zwischen 11. und 13.", gleich(wert(e, "2026-03-12"), 2020d));
    pruefe("dritter Stand", gleich(wert(e, "2026-03-13"), 2040d));
    pruefe("fortgeschrieben", gleich(wert(e, "2026-03-16"), 2040d));
    pruefe("letzter Tag ist heute", e.getTage().get(e.getTage().size() - 1).equals(t("2026-03-20")));
    pruefe("letzter Wert", gleich(e.getLetzterWert(), 2040d));
    pruefe("Zaehler Staende", e.getAnzahlStaende() == 3);
    pruefe("Zaehler rueckgerechnet", e.getAnzahlRechnerisch() == 1);
    pruefe("Zaehler interpoliert: 9 + 1", e.getTageInterpoliert() == 10);
    pruefe("Zaehler fortgeschrieben: 7", e.getTageFortgeschrieben() == 7);
    pruefe("erster/letzter Tag", e.getErster().equals(t("2026-03-01")) && e.getLetzter().equals(t("2026-03-13")));
    pruefe("je Tag genau ein Punkt, aufsteigend", e.getTage().size() == 21 && e.getTage().size() == e.getWerte().size());
    for (int i = 1; i < e.getTage().size(); ++i)
      pruefe("aufsteigend an " + e.getTage().get(i), e.getTage().get(i).equals(e.getTage().get(i - 1).plusDays(1)));

    // fallender Wert und Rundung auf Cent: 100 -> 90 ueber 3 Tage, ein Drittel = 96,666..
    List<DepotReihe.Stand> f = new ArrayList<DepotReihe.Stand>();
    f.add(new DepotReihe.Stand(t("2026-05-01"), 100d, false));
    f.add(new DepotReihe.Stand(t("2026-05-04"), 90d, false));
    DepotReihe.Ergebnis ef = DepotReihe.berechne(f, t("2026-05-04"));
    pruefe("fallend: Drittel", gleich(wert(ef, "2026-05-02"), 96.67d));
    pruefe("fallend: zwei Drittel", gleich(wert(ef, "2026-05-03"), 93.33d));
    pruefe("Rundung auf Cent", wert(ef, "2026-05-02") == 96.67d);
    pruefe("heute gleich letzter Stand: nichts fortgeschrieben", ef.getTageFortgeschrieben() == 0);

    // ein einziger Stand: Tag davor mit 0, dann der Stand, dann fortgeschrieben
    List<DepotReihe.Stand> one = new ArrayList<DepotReihe.Stand>();
    one.add(new DepotReihe.Stand(t("2026-06-10"), 500d, false));
    DepotReihe.Ergebnis eo = DepotReihe.berechne(one, t("2026-06-12"));
    pruefe("ein Stand: 4 Punkte", eo.getTage().size() == 4);
    pruefe("ein Stand: 0 davor", gleich(wert(eo, "2026-06-09"), 0d));
    pruefe("ein Stand: Wert", gleich(wert(eo, "2026-06-10"), 500d) && gleich(wert(eo, "2026-06-12"), 500d));
    pruefe("ein Stand: nichts interpoliert", eo.getTageInterpoliert() == 0);

    // Stand liegt in der Zukunft (Uhr falsch): Reihe endet am Stand
    DepotReihe.Ergebnis ez = DepotReihe.berechne(one, t("2026-06-01"));
    pruefe("Zukunft: endet am Stand", ez.getTage().get(ez.getTage().size() - 1).equals(t("2026-06-10")));

    // Monatsende ueber den Jahreswechsel: 31.12. zwischen zwei Staenden
    List<DepotReihe.Stand> j = new ArrayList<DepotReihe.Stand>();
    j.add(new DepotReihe.Stand(t("2026-12-21"), 1000d, false));
    j.add(new DepotReihe.Stand(t("2027-01-10"), 1200d, false));
    DepotReihe.Ergebnis ej = DepotReihe.berechne(j, t("2027-01-10"));
    pruefe("Jahreswechsel: 31.12. = 10/20 Weg", gleich(wert(ej, "2026-12-31"), 1100d));

    // Stufenreihe (Cash aus Buchungen): zwischen zwei Staenden gilt der fruehere Wert, am Tag des naechsten springt er
    DepotReihe.Ergebnis es = DepotReihe.berechne(l, t("2026-03-20"), true);
    pruefe("Stufen: erster Stand", gleich(wert(es, "2026-03-01"), 1000d));
    pruefe("Stufen: Mitte bleibt beim fruehen Wert", gleich(wert(es, "2026-03-06"), 1000d));
    pruefe("Stufen: Tag vor dem Sprung", gleich(wert(es, "2026-03-10"), 1000d));
    pruefe("Stufen: Sprung am Tag des Standes", gleich(wert(es, "2026-03-11"), 2000d));
    pruefe("Stufen: danach unveraendert", gleich(wert(es, "2026-03-12"), 2000d));
    pruefe("Stufen: dritter Stand", gleich(wert(es, "2026-03-13"), 2040d));
    pruefe("Stufen: fortgeschrieben", gleich(wert(es, "2026-03-20"), 2040d));
    pruefe("Stufen: Beginn weiter 0 vor dem ersten Stand", gleich(es.getWerte().get(0).doubleValue(), 0d) && es.getTage().get(0).equals(t("2026-02-28")));
    pruefe("Stufen: gleiche Zahl Tage wie linear", es.getTage().size() == e.getTage().size());
    pruefe("Standardaufruf bleibt linear", gleich(wert(DepotReihe.berechne(l, t("2026-03-20"), false), "2026-03-06"), 1500d));

    System.out.println(fehler == 0 ? "DepotReiheTest: alles in Ordnung" : "DepotReiheTest: " + fehler + " Fehler");
    if (fehler > 0)
      System.exit(1);
  }
}
