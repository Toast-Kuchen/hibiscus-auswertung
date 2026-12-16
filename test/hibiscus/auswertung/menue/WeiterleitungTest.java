package hibiscus.auswertung.menue;

import java.util.ArrayList;
import java.util.List;

/**
 * Test: Die Weiterleitung aus dem Men\u00fc "myFinance" \u00f6ffnet die Seite eines anderen Plugins, meldet ein fehlendes Plugin oder
 * eine fehlende Klasse mit einem verst\u00e4ndlichen Text und l\u00e4sst Meldungen der Seite selbst unver\u00e4ndert durch.
 * Alles mit Attrappen, ohne Jameica.
 */
public class WeiterleitungTest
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

  /** Eine Umgebung, die merkt, was gefragt wurde. */
  private static class Attrappe implements Weiterleitung.Umgebung
  {
    boolean da = true;
    Exception beimAnlegen = null;
    LinkageError beimLaden = null;
    RuntimeException beimAusfuehren = null;
    final List<String> gefragt = new ArrayList<String>();
    final List<Object> aufgerufen = new ArrayList<Object>();

    public boolean pluginDa(String plugin)
    {
      gefragt.add("plugin:" + plugin);
      return da;
    }

    public Weiterleitung.Ziel ziel(String klasse) throws Exception
    {
      gefragt.add("klasse:" + klasse);
      if (beimAnlegen != null)
        throw beimAnlegen;
      if (beimLaden != null)
        throw beimLaden;
      return new Weiterleitung.Ziel()
      {
        public void ausfuehren(Object context) throws Exception
        {
          aufgerufen.add(context);
          if (beimAusfuehren != null)
            throw beimAusfuehren;
        }
      };
    }
  }

  public static void main(String[] args) throws Exception
  {
    // 1. Alles da: die Seite wird mit dem Kontext ge\u00f6ffnet, in dieser Reihenfolge gefragt.
    Attrappe a = new Attrappe();
    Object ctx = new Object();
    Weiterleitung.oeffnen(a, "hibiscus.depot", "Depot", "hibiscus.depot.gui.DepotOpen", ctx);
    pruefe("Seite einmal aufgerufen", a.aufgerufen.size() == 1);
    pruefe("Kontext durchgereicht", a.aufgerufen.size() == 1 && a.aufgerufen.get(0) == ctx);
    pruefe("erst Plugin, dann Klasse gefragt",
        a.gefragt.equals(java.util.Arrays.asList("plugin:hibiscus.depot", "klasse:hibiscus.depot.gui.DepotOpen")));

    // 2. Plugin fehlt: Hinweis mit dem Namen, die Klasse wird gar nicht erst gesucht.
    Attrappe b = new Attrappe();
    b.da = false;
    try
    {
      Weiterleitung.oeffnen(b, "hibiscus.steuer", "Steuer", "hibiscus.steuer.gui.SteuerOpen", null);
      pruefe("fehlendes Plugin muss einen Fehler geben", false);
    }
    catch (Weiterleitung.Fehler e)
    {
      pruefe("Text nennt das Plugin", e.getMessage().contains("\"Steuer\""));
      pruefe("Text sagt, dass es fehlt", e.getMessage().contains("nicht installiert"));
    }
    pruefe("bei fehlendem Plugin keine Klasse gesucht", b.gefragt.size() == 1);
    pruefe("bei fehlendem Plugin nichts ge\u00f6ffnet", b.aufgerufen.isEmpty());

    // 3. Klasse fehlt (altes Plugin): Hinweis mit dem Klassennamen und Ursache.
    Attrappe c = new Attrappe();
    c.beimAnlegen = new ClassNotFoundException("hibiscus.depot.gui.ImportOpen");
    try
    {
      Weiterleitung.oeffnen(c, "hibiscus.depot", "Depot und Kontoimporte", "hibiscus.depot.gui.ImportOpen", null);
      pruefe("fehlende Klasse muss einen Fehler geben", false);
    }
    catch (Weiterleitung.Fehler e)
    {
      pruefe("Text nennt die Klasse", e.getMessage().contains("hibiscus.depot.gui.ImportOpen"));
      pruefe("Text r\u00e4t zum Aktualisieren", e.getMessage().contains("aktualisieren"));
      pruefe("Ursache bleibt erhalten", e.getCause() == c.beimAnlegen);
    }
    pruefe("bei fehlender Klasse nichts ge\u00f6ffnet", c.aufgerufen.isEmpty());

    // 4. Linkage-Fehler (Klasse passt nicht zur Version) wird ebenfalls zu einem Hinweis.
    Attrappe d = new Attrappe();
    d.beimLaden = new NoClassDefFoundError("x");
    try
    {
      Weiterleitung.oeffnen(d, "hibiscus.depot", "Depot", "hibiscus.depot.gui.DepotOpen", null);
      pruefe("Linkage-Fehler muss einen Fehler geben", false);
    }
    catch (Weiterleitung.Fehler e)
    {
      pruefe("Ursache ist der Linkage-Fehler", e.getCause() == d.beimLaden);
    }

    // 5. Was die Seite selbst wirft, geht unver\u00e4ndert durch (zum Beispiel eine Meldung f\u00fcr den Benutzer).
    Attrappe e5 = new Attrappe();
    e5.beimAusfuehren = new IllegalStateException("Meldung der Seite");
    try
    {
      Weiterleitung.oeffnen(e5, "hibiscus.bankimport", "Banken und Depot-Cash", "hibiscus.bankimport.gui.BankimportOpen", null);
      pruefe("Fehler der Seite muss durchgehen", false);
    }
    catch (IllegalStateException e)
    {
      pruefe("Meldung der Seite unver\u00e4ndert", "Meldung der Seite".equals(e.getMessage()));
    }
    catch (Exception e)
    {
      pruefe("Fehler der Seite darf nicht umgewandelt werden: " + e, false);
    }

    if (fehler > 0)
    {
      System.out.println(fehler + " Fehler.");
      System.exit(1);
    }
    System.out.println("WeiterleitungTest: alle Pruefungen bestanden.");
  }
}
