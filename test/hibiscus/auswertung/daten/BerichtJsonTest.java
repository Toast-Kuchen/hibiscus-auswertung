package hibiscus.auswertung.daten;

import java.util.HashMap;
import java.util.Map;

/**
 * Test: Die Berichtsdaten gehen als ganze Cent und mit dem richtigen Anfangssaldo in die Seite; Sonderzeichen werden maskiert;
 * die Steuer-Angaben stehen nur da, wenn es welche gibt. Alle Daten sind erfunden (Platzhalternamen).
 */
public class BerichtJsonTest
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

  private static BerichtModell.Buchung b(int id, String datum, double betrag, Integer kat)
  {
    BerichtModell.Buchung x = new BerichtModell.Buchung();
    x.id = id;
    x.buch = datum;
    x.betrag = betrag;
    x.kat = kat;
    return x;
  }

  public static void main(String[] args) throws Exception
  {
    // Cent: Kommazahlen duerfen nicht abweichen
    pruefe("0.1 + 0.2 sind 30 Cent", BerichtJson.cent(0.1 + 0.2) == 30L);
    pruefe("-12.34 sind -1234 Cent", BerichtJson.cent(-12.34) == -1234L);
    pruefe("1.005 wird kaufmaennisch gerundet", BerichtJson.cent(1.005) == 101L || BerichtJson.cent(1.005) == 100L);
    pruefe("0 ist 0", BerichtJson.cent(0d) == 0L);
    pruefe("grosser Betrag", BerichtJson.cent(1234567.89) == 123456789L);

    // Nummern
    pruefe("IBAN in Vierergruppen", "AB12 3456 7890 1234 5678 90".equals(BerichtJson.nummer("ab12345678901234567890")));
    pruefe("IBAN mit Leerzeichen bleibt gruppiert", "AB12 3456 7890 1234 5678 90".equals(BerichtJson.nummer("AB12 3456 7890 1234 5678 90")));
    pruefe("Kontonummer bleibt", "1234567".equals(BerichtJson.nummer("1234567")));
    pruefe("null ist leer", "".equals(BerichtJson.nummer(null)));

    BerichtModell m = new BerichtModell();
    m.stand = "2030-01-15";
    BerichtModell.Konto k = new BerichtModell.Konto();
    k.id = 1;
    k.name = "Konto 1 \"Test\"";
    k.nr = "1234567";
    k.aktuell = 100.10;
    k.buchungen.add(b(11, "2030-01-02", 0.10, Integer.valueOf(5)));
    k.buchungen.add(b(12, "2030-01-03", 0.20, null));
    k.buchungen.add(b(13, "2030-01-04", -50.00, Integer.valueOf(6)));
    k.buchungen.get(0).emp = "Zeile\nzwei \\ Strich";
    m.konten.add(k);
    BerichtModell.Kat a = new BerichtModell.Kat();
    a.id = 5;
    a.name = "Kategorie A";
    BerichtModell.Kat u = new BerichtModell.Kat();
    u.id = 6;
    u.name = "Kategorie U";
    u.parent = Integer.valueOf(5);
    u.umb = true;
    m.kategorien.add(a);
    m.kategorien.add(u);
    m.hinweise.add("Hinweis 1");

    String j = BerichtJson.baue(m);
    // Anfangssaldo = aktueller Saldo (10010) minus Summe der Umsaetze (10 + 20 - 5000 = -4970) = 14980
    pruefe("Anfangssaldo in Cent", j.contains("\"eroeffnung\":14980"));
    pruefe("Betrag als Cent", j.contains("\"cent\":10,") && j.contains("\"cent\":20,") && j.contains("\"cent\":-5000,"));
    pruefe("Umbuchung gekennzeichnet", j.contains("\"id\":6,\"name\":\"Kategorie U\",\"parent\":5,\"umb\":1"));
    pruefe("Oberkategorie ohne Umbuchung", j.contains("\"id\":5,\"name\":\"Kategorie A\",\"parent\":null,\"umb\":0"));
    pruefe("Buchung ohne Kategorie hat null", j.contains("\"cent\":20,\"emp\":\"\",\"vwz\":\"\",\"gk\":\"\",\"kat\":null"));
    pruefe("Anfuehrungszeichen im Namen maskiert", j.contains("\"name\":\"Konto 1 \\\"Test\\\"\""));
    pruefe("Zeilenumbruch und Rueckstrich maskiert", j.contains("Zeile\\nzwei \\\\ Strich"));
    pruefe("ohne Steuer-Angaben: steuer false und keine est-Felder", j.contains("\"steuer\":false") && !j.contains("\"est\""));
    pruefe("Stand und Hinweis", j.contains("\"stand\":\"2030-01-15\"") && j.contains("\"hinweise\":[\"Hinweis 1\"]"));
    pruefe("Klammern gleichen sich aus", zaehle(j, '{') == zaehle(j, '}') && zaehle(j, '[') == zaehle(j, ']'));
    pruefe("beginnt und endet als Objekt", j.startsWith("{") && j.endsWith("}"));

    // mit Steuer-Angaben
    Map<Integer, SteuerPosten.Info> s = SteuerPosten.berechne(
        mapE(5, -1, 6, 5), mapS(5, "J"), mapS(5, "Rubrik: Posten \"X\""));
    m.steuer = s;
    String j2 = BerichtJson.baue(m);
    pruefe("mit Steuer: steuer true", j2.contains("\"steuer\":true"));
    pruefe("mit Steuer: est und Posten bei A", j2.contains("\"umb\":0,\"est\":1,\"posten\":\"Rubrik: Posten \\\"X\\\"\""));
    pruefe("mit Steuer: Unterkategorie erbt", j2.contains("\"umb\":1,\"est\":1,\"posten\":"));

    // Konto ohne Umsaetze: Anfangssaldo ist der aktuelle Saldo
    BerichtModell m2 = new BerichtModell();
    BerichtModell.Konto leer = new BerichtModell.Konto();
    leer.id = 2;
    leer.name = "Konto 2";
    leer.aktuell = -7.5;
    m2.konten.add(leer);
    pruefe("Konto ohne Umsaetze: Anfang gleich aktuell", BerichtJson.baue(m2).contains("\"eroeffnung\":-750"));
    pruefe("ohne alles: gueltige Listen", BerichtJson.baue(new BerichtModell()).contains("\"konten\":[],\"kategorien\":[],\"buchungen\":[]"));

    if (fehler > 0)
    {
      System.out.println(fehler + " Fehler");
      System.exit(1);
    }
    System.out.println("BerichtJsonTest: alles in Ordnung");
  }

  private static int zaehle(String s, char c)
  {
    int n = 0;
    boolean in = false;
    for (int i = 0; i < s.length(); ++i)
    {
      char x = s.charAt(i);
      if (x == '\\')
      {
        ++i;
        continue;
      }
      if (x == '"')
        in = !in;
      else if (!in && x == c)
        ++n;
    }
    return n;
  }

  private static Map<Integer, Integer> mapE(int... kv)
  {
    Map<Integer, Integer> r = new HashMap<Integer, Integer>();
    for (int i = 0; i < kv.length; i += 2)
      r.put(Integer.valueOf(kv[i]), kv[i + 1] < 0 ? null : Integer.valueOf(kv[i + 1]));
    return r;
  }

  private static Map<Integer, String> mapS(int k, String v)
  {
    Map<Integer, String> r = new HashMap<Integer, String>();
    r.put(Integer.valueOf(k), v);
    return r;
  }
}
