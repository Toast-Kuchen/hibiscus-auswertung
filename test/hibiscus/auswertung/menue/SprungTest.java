package hibiscus.auswertung.menue;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Test: Der Doppelklick im Cockpit f\u00fchrt zum richtigen Ziel (Umsatz, Umsatzliste, Depot-Seite oder Hinweis), und die Grenzen der
 * Nummern in {@link Sprung} stimmen mit denen \u00fcberein, die CockpitDaten und DepotLeser tats\u00e4chlich vergeben.
 * Alles ohne Jameica. Aufruf: SprungTest &lt;plugin/src&gt;.
 */
public class SprungTest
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

  private static void ziel(String was, String art, int id, Sprung.Ziel erwartet)
  {
    Sprung.Ergebnis e = Sprung.pruefe(art, id);
    pruefe(was + ": Ziel " + e.ziel + " statt " + erwartet, e.ziel == erwartet);
    if (erwartet == Sprung.Ziel.HINWEIS)
      pruefe(was + ": Hinweis fehlt", e.hinweis != null && e.hinweis.length() > 10);
    else
    {
      pruefe(was + ": Hinweis ohne Grund", e.hinweis == null);
      pruefe(was + ": Nummer ver\u00e4ndert", e.id == id);
    }
  }

  private static String lies(File f) throws Exception
  {
    return new String(Files.readAllBytes(f.toPath()), StandardCharsets.ISO_8859_1);
  }

  /** @return die ganze Zahl, die der erste Treffer des Musters (eine Gruppe) in der Datei liefert. */
  private static int zahl(File f, String muster) throws Exception
  {
    Matcher m = Pattern.compile(muster).matcher(lies(f));
    if (!m.find())
    {
      pruefe(f.getName() + ": Muster nicht gefunden: " + muster, false);
      return -1;
    }
    return Integer.parseInt(m.group(1));
  }

  public static void main(String[] args) throws Exception
  {
    // Ums\u00e4tze
    ziel("Umsatz 1", "umsatz", 1, Sprung.Ziel.UMSATZ);
    ziel("Umsatz hoch, aber noch von Hibiscus", "umsatz", Sprung.ERSTE_CASH_BUCHUNG - 1, Sprung.Ziel.UMSATZ);
    ziel("erste Cash-Buchung", "umsatz", Sprung.ERSTE_CASH_BUCHUNG, Sprung.Ziel.HINWEIS);
    ziel("sp\u00e4tere Cash-Buchung", "umsatz", Sprung.ERSTE_CASH_BUCHUNG + 77, Sprung.Ziel.HINWEIS);
    ziel("Umsatz 0", "umsatz", 0, Sprung.Ziel.HINWEIS);
    ziel("Umsatz negativ", "umsatz", -5, Sprung.Ziel.HINWEIS);

    // Konten
    ziel("Konto 1", "konto", 1, Sprung.Ziel.KONTO);
    ziel("letztes Konto von Hibiscus", "konto", Sprung.ERSTES_PSEUDO_KONTO - 1, Sprung.Ziel.KONTO);
    ziel("erstes Depot", "konto", Sprung.ERSTES_PSEUDO_KONTO, Sprung.Ziel.DEPOT);
    ziel("Platzhalter-Depot", "konto", 1500001, Sprung.Ziel.DEPOT);
    ziel("Depot-Cash", "konto", 2000000, Sprung.Ziel.DEPOT);
    ziel("Konto 0", "konto", 0, Sprung.Ziel.HINWEIS);

    // Unbekannte Anfragen
    ziel("unbekannte Art", "depot", 5, Sprung.Ziel.HINWEIS);
    ziel("keine Art", null, 5, Sprung.Ziel.HINWEIS);
    ziel("Art gro\u00dfgeschrieben", "UMSATZ", 5, Sprung.Ziel.HINWEIS);

    // Die Grenzen stimmen mit dem \u00fcberein, was die Daten tats\u00e4chlich vergeben.
    if (args.length > 0)
    {
      File src = new File(args[0]);
      File daten = new File(src, "hibiscus/auswertung/daten/CockpitDaten.java");
      File leser = new File(src, "hibiscus/auswertung/daten/DepotLeser.java");
      int cash = zahl(daten, "ID_CASH_BUCHUNG\\s*=\\s*(\\d+)\\s*;");
      pruefe("ERSTE_CASH_BUCHUNG weicht von CockpitDaten ab (" + cash + ")", cash == Sprung.ERSTE_CASH_BUCHUNG);
      int basis = zahl(leser, "int basis = bargeld \\? \\d+ : (\\d+);");
      pruefe("ERSTES_PSEUDO_KONTO weicht vom Depot-Anteil in DepotLeser ab (" + basis + ")", basis == Sprung.ERSTES_PSEUDO_KONTO);
      int bargeld = zahl(leser, "int basis = bargeld \\? (\\d+) : \\d+;");
      pruefe("Depot-Cash liegt unter der Grenze der Pseudo-Konten (" + bargeld + ")", bargeld >= Sprung.ERSTES_PSEUDO_KONTO);
    }
    else
    {
      pruefe("Aufruf ohne Quellordner: Grenzen nicht gegen den Code gepr\u00fcft", false);
    }

    if (fehler > 0)
    {
      System.out.println("SprungTest: " + fehler + " FEHL");
      System.exit(1);
    }
    System.out.println("SprungTest: alle Pr\u00fcfungen bestanden");
  }
}
