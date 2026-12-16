package hibiscus.auswertung.daten;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Welche Kategorien von den Auswertungen ausgeschlossen sind (Hibiscus: "In Auswertungen ignorieren"): die Kategorien mit dem
 * H\u00e4kchen und alle Unterkategorien darunter, beliebig tief. Hibiscus rechnet das genauso (UmsatzTypUtil.isExcludedFromReports);
 * hier wird es selbst gerechnet, damit das Cockpit nicht von dieser einen Methode abh\u00e4ngt (eine \u00e4ltere Hibiscus-Version hat sie
 * vielleicht nicht, dann st\u00fcnden Umbuchungen stillschweigend in Einnahmen und Ausgaben). Die Rechnung kennt Jameica nicht und ist
 * ohne Jameica testbar.
 */
public final class Ausschluss
{
  private Ausschluss()
  {
  }

  /**
   * @param eltern Nummer jeder Kategorie auf die Nummer ihrer Oberkategorie (null oder eine unbekannte Nummer: oberste Ebene).
   * @param mitHaken die Kategorien, die selbst das H\u00e4kchen tragen.
   * @return die Nummern aller Kategorien, die ausgeschlossen sind (mit H\u00e4kchen oder unter einer solchen).
   */
  public static Set<Integer> berechne(Map<Integer, Integer> eltern, Set<Integer> mitHaken)
  {
    Set<Integer> result = new HashSet<Integer>();
    for (Integer id : eltern.keySet())
    {
      Integer cur = id;
      // h\u00f6chstens 100 Schritte, damit ein Kreis in den Daten nicht h\u00e4ngen bleibt
      for (int i = 0; i < 100 && cur != null; ++i)
      {
        if (mitHaken.contains(cur))
        {
          result.add(id);
          break;
        }
        Integer next = eltern.get(cur);
        // eine Oberkategorie, die es nicht gibt, gilt als oberste Ebene
        cur = next != null && eltern.containsKey(next) ? next : null;
      }
    }
    return result;
  }
}
