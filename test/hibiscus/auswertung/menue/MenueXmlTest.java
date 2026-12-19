package hibiscus.auswertung.menue;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

/**
 * Test: Der Men\u00fczweig "myFinance" in der plugin.xml des Cockpits hat die beschlossene Form (Martim, 16.12.2026): ein Oberpunkt
 * mit den Eintr\u00e4gen Cockpit, Berichte (ab 20.12.2026), Banken und Depot-Cash, Depot und Kontoimporte (darin Importe und Analyse), Steuer, in dieser Reihenfolge.
 * Gepr\u00fcft werden au\u00dferdem eindeutige Kennungen, kein "&amp;" in Namen (SWT liest es als Tastenk\u00fcrzel), vorhandene Aktionsklassen
 * im Cockpit und die eigenen Symbole. Argumente: plugin.xml, Ordner plugin/src, Ordner plugin/resources/img.
 */
public class MenueXmlTest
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

  private static List<Element> kinder(Element e)
  {
    List<Element> l = new ArrayList<Element>();
    for (Node n = e.getFirstChild(); n != null; n = n.getNextSibling())
      if (n instanceof Element && "item".equals(n.getNodeName()))
        l.add((Element) n);
    return l;
  }

  private static List<String> namen(List<Element> l)
  {
    List<String> r = new ArrayList<String>();
    for (Element e : l)
      r.add(e.getAttribute("name"));
    return r;
  }

  private static void alle(Element e, List<Element> sammlung)
  {
    for (Element k : kinder(e))
    {
      sammlung.add(k);
      alle(k, sammlung);
    }
  }

  public static void main(String[] args) throws Exception
  {
    File xml = new File(args[0]);
    File quellen = new File(args[1]);
    File bilder = new File(args[2]);

    Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(xml);
    Element navi = (Element) doc.getElementsByTagName("navigation").item(0);
    pruefe("Die plugin.xml hat einen Abschnitt navigation", navi != null);
    if (navi == null)
    {
      System.out.println("1 Fehler.");
      System.exit(1);
    }

    List<Element> oben = kinder(navi);
    pruefe("Genau ein Oberpunkt", oben.size() == 1);
    Element wurzel = oben.get(0);
    pruefe("Oberpunkt hei\u00dft myFinance", "myFinance".equals(wurzel.getAttribute("name")));
    pruefe("Oberpunkt hat das Wallet-Symbol (zu)", "wallet-open.png".equals(wurzel.getAttribute("icon-close")));
    pruefe("Oberpunkt hat das Wallet-Symbol (auf)", "wallet-open.png".equals(wurzel.getAttribute("icon-open")));
    pruefe("Oberpunkt hat keine eigene Aktion", wurzel.getAttribute("action").isEmpty());
    pruefe("Oberpunkt wird nicht eingeklappt gestartet (kein expanded=false)", !"false".equals(wurzel.getAttribute("expanded")));

    List<Element> ebene2 = kinder(wurzel);
    pruefe("Reihenfolge der Eintr\u00e4ge: " + namen(ebene2),
        namen(ebene2).equals(java.util.Arrays.asList("Cockpit", "Berichte", "Banken und Depot-Cash", "Depot und Kontoimporte", "Steuer")));
    for (Element e : ebene2)
      if ("Depot und Kontoimporte".equals(e.getAttribute("name")))
        pruefe("Importe und Analyse stehen unter Depot und Kontoimporte: " + namen(kinder(e)), namen(kinder(e)).equals(java.util.Arrays.asList("Importe", "Analyse")));

    List<Element> alle = new ArrayList<Element>();
    alle(navi, alle);
    Set<String> ids = new HashSet<String>();
    for (Element e : alle)
    {
      String id = e.getAttribute("id");
      String name = e.getAttribute("name");
      pruefe("Kennung vorhanden: " + name, !id.isEmpty());
      pruefe("Kennung eindeutig: " + id, ids.add(id));
      pruefe("Kennung im Zweig myFinance: " + id, id.startsWith("hibiscus.myfinance.navi"));
      pruefe("Kein &-Zeichen im Namen: " + name, name.indexOf('&') < 0);
      pruefe("Symbol angegeben: " + name, !e.getAttribute("icon-close").isEmpty());

      String aktion = e.getAttribute("action");
      if (!aktion.isEmpty() && aktion.startsWith("hibiscus.auswertung."))
      {
        File f = new File(quellen, aktion.replace('.', '/') + ".java");
        pruefe("Aktionsklasse im Cockpit vorhanden: " + aktion, f.isFile());
      }
      String symbol = e.getAttribute("icon-close");
      if (symbol.startsWith("hibiscus-cockpit"))
        pruefe("Eigenes Symbol vorhanden: " + symbol, new File(bilder, symbol).isFile());
    }

    // Die Eintr\u00e4ge f\u00fcr fremde Seiten gehen \u00fcber die Weiterleitung im Cockpit, nicht \u00fcber Klassen der anderen Plugins.
    for (Element e : alle)
    {
      String aktion = e.getAttribute("action");
      if (!aktion.isEmpty() && !aktion.equals("hibiscus.auswertung.gui.CockpitOpen") && !aktion.equals("hibiscus.auswertung.gui.BerichteOpen"))
        pruefe("Fremde Seite nur \u00fcber MenueSeite: " + aktion, aktion.startsWith("hibiscus.auswertung.gui.Menue"));
    }

    // Jeder Eintrag \u00f6ffnet genau seine Seite, zeigt sein Symbol, und die Hinweis-Aktion nennt Plugin und Zielklasse richtig.
    // Dieselben Zielklassen und Symbole pr\u00fcft jedes andere Plugin in seinem eigenen Test (Vertrag), damit beide Seiten \u00fcbereinstimmen.
    // Spalten: Name, Aktionsklasse im Cockpit, Symbol, Plugin, Zielklasse (leer, wenn die Seite im Cockpit selbst liegt).
    String[][] soll = {
      { "Cockpit", "hibiscus.auswertung.gui.CockpitOpen", "hibiscus-cockpit.png", "", "" },
      { "Berichte", "hibiscus.auswertung.gui.BerichteOpen", "emblem-documents.png", "", "" },
      { "Banken und Depot-Cash", "hibiscus.auswertung.gui.MenueBankimport", "hibiscus-bankimport.png", "hibiscus.bankimport", "hibiscus.bankimport.gui.BankimportOpen" },
      { "Depot und Kontoimporte", "hibiscus.auswertung.gui.MenueDepot", "hibiscus-depot.png", "hibiscus.depot", "hibiscus.depot.gui.DepotOpen" },
      { "Importe", "hibiscus.auswertung.gui.MenueImporte", "document-save.png", "hibiscus.depot", "hibiscus.depot.gui.ImportOpen" },
      { "Analyse", "hibiscus.auswertung.gui.MenueAnalyse", "office-chart-area-focus-peak-node.png", "hibiscus.depot", "hibiscus.depot.gui.AnalyseOpen" },
      { "Steuer", "hibiscus.auswertung.gui.MenueSteuer", "hibiscus-steuer.png", "hibiscus.steuer", "hibiscus.steuer.gui.SteuerOpen" },
    };
    for (String[] z : soll)
    {
      Element e = null;
      for (Element x : alle)
        if (z[0].equals(x.getAttribute("name")))
          e = x;
      pruefe("Eintrag vorhanden: " + z[0], e != null);
      if (e == null)
        continue;
      pruefe("Eintrag " + z[0] + " \u00f6ffnet " + z[1], z[1].equals(e.getAttribute("action")));
      pruefe("Eintrag " + z[0] + " zeigt " + z[2], z[2].equals(e.getAttribute("icon-close")));
      if (!z[3].isEmpty())
      {
        File f = new File(quellen, z[1].replace('.', '/') + ".java");
        String text = f.isFile() ? new String(java.nio.file.Files.readAllBytes(f.toPath()), java.nio.charset.StandardCharsets.ISO_8859_1) : "";
        pruefe("Hinweis-Aktion " + z[1] + " nennt Plugin und Zielklasse",
            text.contains("super(\"" + z[3] + "\", ") && text.contains("\"" + z[4] + "\")"));
      }
    }

    if (fehler > 0)
    {
      System.out.println(fehler + " Fehler.");
      System.exit(1);
    }
    System.out.println("MenueXmlTest: alle Pruefungen bestanden (" + alle.size() + " Eintraege).");
  }
}
