package hibiscus.auswertung.daten;

import java.util.HashSet;
import java.util.Set;

/**
 * Die Konten in Hibiscus, in die das Depot-Plugin die Werte der Broker (Cash und Depotwert) als Saldo schreibt ("Spiegel"). Ihr Saldo ist
 * eine Kopie von Werten, die das Cockpit schon aus den Tabellen des Depot-Plugins liest (Depotreihe und Cash); wuerden die Konten als normale
 * Konten noch einmal gezaehlt, stuende das Vermoegen doppelt in der Summe. Deshalb bleiben sie hier weg. Es wird nur gelesen.
 *
 * Die Zuordnung steht in der Tabelle "hibdepot_spiegel" des Depot-Plugins (Spalte konto_id). Gibt es die Tabelle nicht (Depot-Plugin alt oder
 * nicht installiert), gibt es auch keine Spiegel-Konten, und nichts wird weggelassen.
 */
public final class SpiegelKonten
{
  private SpiegelKonten()
  {
  }

  /**
   * @param abfrage die Datenbankabfrage.
   * @return die Nummern der Konten in Hibiscus, die ein Spiegel sind; leer, wenn die Tabelle fehlt oder nicht lesbar ist.
   */
  public static Set<Integer> lese(DepotLeser.Abfrage abfrage)
  {
    Set<Integer> result = new HashSet<Integer>();
    // Die Tabelle gibt es erst, wenn die Seiten des Depot-Plugins einmal offen waren. Vorher nachsehen: ein gescheiterter Befehl
    // wird von Jameica als Fehler protokolliert und verhindert die automatische Sicherung beim Beenden.
    if (!Tabellen.tabelleDa(abfrage, "hibdepot_spiegel"))
      return result;
    try
    {
      for (Object[] z : abfrage.zeilen("select konto_id from hibdepot_spiegel"))
      {
        if (z.length > 0 && z[0] instanceof Number)
          result.add(Integer.valueOf(((Number) z[0]).intValue()));
      }
    }
    catch (Exception e)
    {
      // Keine Tabelle: dann gibt es keine Spiegel-Konten.
      return new HashSet<Integer>();
    }
    return result;
  }
}
