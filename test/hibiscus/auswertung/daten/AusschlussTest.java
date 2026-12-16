package hibiscus.auswertung.daten;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Test: Das H\u00e4kchen "In Auswertungen ignorieren" gilt f\u00fcr die Kategorie selbst und f\u00fcr alle Unterkategorien darunter, nicht f\u00fcr
 * Geschwister und Oberkategorien. Mit erfundenen Nummern, ohne Jameica.
 */
public class AusschlussTest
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

  private static Set<Integer> menge(Integer... ids)
  {
    return new HashSet<Integer>(Arrays.asList(ids));
  }

  public static void main(String[] args)
  {
    // Baum: 1 (oben) -> 2, 3; 3 -> 4; 5 (oben, eigener Baum) -> 6; 7 (oben, Oberkategorie 99 gibt es nicht)
    Map<Integer, Integer> eltern = new HashMap<Integer, Integer>();
    eltern.put(1, null);
    eltern.put(2, 1);
    eltern.put(3, 1);
    eltern.put(4, 3);
    eltern.put(5, null);
    eltern.put(6, 5);
    eltern.put(7, 99);

    // H\u00e4kchen auf der obersten Kategorie: der ganze Baum, sonst nichts
    pruefe("oben: ganzer Baum", Ausschluss.berechne(eltern, menge(1)).equals(menge(1, 2, 3, 4)));
    // H\u00e4kchen mitten im Baum: die Kategorie und darunter, nicht dar\u00fcber, nicht daneben
    pruefe("Mitte: Kategorie und darunter", Ausschluss.berechne(eltern, menge(3)).equals(menge(3, 4)));
    // H\u00e4kchen auf einem Blatt
    pruefe("Blatt: nur das Blatt", Ausschluss.berechne(eltern, menge(2)).equals(menge(2)));
    // H\u00e4kchen an zwei Stellen
    pruefe("zwei Stellen", Ausschluss.berechne(eltern, menge(2, 6)).equals(menge(2, 6)));
    // kein H\u00e4kchen
    pruefe("kein H\u00e4kchen: nichts", Ausschluss.berechne(eltern, menge()).isEmpty());
    // Oberkategorie, die es nicht gibt: gilt als oberste Ebene
    pruefe("Oberkategorie fehlt", Ausschluss.berechne(eltern, menge(7)).equals(menge(7)));
    pruefe("Haken auf fehlender Oberkategorie ohne Wirkung", Ausschluss.berechne(eltern, menge(99)).isEmpty());
    // H\u00e4kchen in einem anderen Baum wirkt nicht her\u00fcber
    pruefe("anderer Baum", !Ausschluss.berechne(eltern, menge(5)).contains(2));

    // Kreis in den Daten (kommt nicht vor): ohne H\u00e4kchen kein Ergebnis und kein H\u00e4ngenbleiben
    Map<Integer, Integer> kreis = new HashMap<Integer, Integer>();
    kreis.put(1, 2);
    kreis.put(2, 1);
    pruefe("Kreis ohne H\u00e4kchen", Ausschluss.berechne(kreis, menge()).isEmpty());
    pruefe("Kreis mit H\u00e4kchen", Ausschluss.berechne(kreis, menge(1)).equals(menge(1, 2)));

    if (fehler > 0)
    {
      System.out.println("AusschlussTest: " + fehler + " FEHL");
      System.exit(1);
    }
    System.out.println("AusschlussTest: alle Pr\u00fcfungen bestanden");
  }
}
