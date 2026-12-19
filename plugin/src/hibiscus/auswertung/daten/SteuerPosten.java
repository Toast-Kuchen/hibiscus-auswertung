package hibiscus.auswertung.daten;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Liest die Zuordnung von Kategorien zu Steuer-Posten aus den Tabellen des Steuer-Plugins (nur lesend), damit der Steuerbericht
 * im Cockpit die Kategorien nach Posten gruppieren kann. Das Cockpit schreibt dort nichts und haengt nicht vom Steuer-Plugin ab:
 * Gibt es die Tabellen nicht (Plugin fehlt, Seiten nie geoeffnet) oder fehlt eine Spalte, ist das Ergebnis leer.
 *
 * Es gilt dieselbe Vererbung wie im Steuer-Plugin: Ohne eigene Entscheidung gilt die der Oberkategorie, und so weiter nach oben.
 * Die Rechnung (berechne) kennt weder Jameica noch eine Datenbank und ist einzeln getestet.
 */
public final class SteuerPosten
{
  private SteuerPosten()
  {
  }

  /** Was fuer eine Kategorie gilt: ob sie fuer die Steuer zaehlt und zu welchem Posten sie gehoert. */
  public static final class Info
  {
    /** true, wenn die Kategorie (eigene oder geerbte Entscheidung) fuer die Einkommensteuer zaehlt. */
    public final boolean est;
    /** Anzeigetext des Postens ("Rubrik: Name" oder nur "Name"), null ohne Posten. */
    public final String posten;

    Info(boolean est, String posten)
    {
      this.est = est;
      this.posten = posten;
    }
  }

  /**
   * @param abfrage die Datenbankabfrage.
   * @return Nummer der Kategorie auf die geltende Zuordnung; leer, wenn die Tabellen oder Spalten fehlen.
   */
  public static Map<Integer, Info> lese(DepotLeser.Abfrage abfrage)
  {
    Map<Integer, Info> leer = new HashMap<Integer, Info>();
    // Vorher nachsehen: ein gescheiterter Befehl wird von Jameica als Fehler protokolliert und verhindert die automatische Sicherung beim Beenden.
    if (!Tabellen.tabelleDa(abfrage, "hibsteuer_kategorie") || !Tabellen.tabelleDa(abfrage, "hibsteuer_posten"))
      return leer;
    String[] spalten = { "kat_id", "eltern_id", "est", "posten_id" };
    for (String s : spalten)
    {
      if (!Tabellen.spalteDa(abfrage, "hibsteuer_kategorie", s))
        return leer;
    }
    try
    {
      Map<String, String> anzeige = new HashMap<String, String>();
      for (Object[] z : abfrage.zeilen("select id, rubrik, name from hibsteuer_posten"))
      {
        if (z.length < 3 || z[0] == null)
          continue;
        String rubrik = z[1] == null ? "" : String.valueOf(z[1]).trim();
        String name = z[2] == null ? "" : String.valueOf(z[2]).trim();
        anzeige.put(String.valueOf(z[0]), rubrik.length() == 0 ? name : rubrik + ": " + name);
      }

      Map<Integer, Integer> eltern = new HashMap<Integer, Integer>();
      Map<Integer, String> estEigen = new HashMap<Integer, String>();
      Map<Integer, String> postenEigen = new HashMap<Integer, String>();
      List<Object[]> kat = abfrage.zeilen("select kat_id, eltern_id, est, posten_id from hibsteuer_kategorie");
      for (Object[] z : kat)
      {
        if (z.length < 4 || !(z[0] instanceof Number))
          continue;
        Integer id = Integer.valueOf(((Number) z[0]).intValue());
        eltern.put(id, z[1] instanceof Number ? Integer.valueOf(((Number) z[1]).intValue()) : null);
        if (z[2] != null)
          estEigen.put(id, String.valueOf(z[2]));
        if (z[3] != null && anzeige.containsKey(String.valueOf(z[3])))
          postenEigen.put(id, anzeige.get(String.valueOf(z[3])));
      }
      return berechne(eltern, estEigen, postenEigen);
    }
    catch (Exception e)
    {
      return leer;
    }
  }

  /**
   * @param eltern Nummer jeder Kategorie auf die Nummer ihrer Oberkategorie (null oder unbekannt: oberste Ebene).
   * @param estEigen die eigene Entscheidung: "J" zaehlt, "N" zaehlt bewusst nicht; fehlt die Kategorie hier, erbt sie.
   * @param postenEigen der eigene Posten (Anzeigetext); fehlt die Kategorie hier, erbt sie.
   * @return die geltende Zuordnung jeder Kategorie aus "eltern".
   */
  public static Map<Integer, Info> berechne(Map<Integer, Integer> eltern, Map<Integer, String> estEigen, Map<Integer, String> postenEigen)
  {
    Map<Integer, Info> result = new HashMap<Integer, Info>();
    for (Integer id : eltern.keySet())
    {
      String est = null;
      String posten = null;
      Set<Integer> besucht = new HashSet<Integer>();
      Integer cur = id;
      // Hoechstens einmal je Kategorie, damit ein Kreis in den Daten nicht haengen bleibt.
      while (cur != null && besucht.add(cur))
      {
        if (est == null && estEigen.get(cur) != null)
          est = estEigen.get(cur);
        if (posten == null && postenEigen.get(cur) != null)
          posten = postenEigen.get(cur);
        if (est != null && posten != null)
          break;
        Integer next = eltern.get(cur);
        cur = next != null && eltern.containsKey(next) ? next : null;
      }
      result.put(id, new Info("J".equals(est), posten));
    }
    return result;
  }
}
