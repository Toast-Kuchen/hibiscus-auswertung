package hibiscus.auswertung.gui;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Prueft am Quelltext, dass kein Bedienelement ohne Hilfezeile bleibt: Jeder Knopf von Jameica entsteht als HilfeButton,
 * und jeder Knopf auf den Seiten (index.html von Cockpit und Berichte) hat ein title. Argumente: der Ordner "gui" und die Seiten.
 */
public class HilfeTest
{
  private static int fehler = 0;
  private static int geprueft = 0;

  private static void pruefe(String was, boolean ok)
  {
    if (!ok)
    {
      ++fehler;
      System.out.println("FEHLER: " + was);
    }
  }

  /** Zerlegt eine Argumentliste an den Kommas ausserhalb von Zeichenketten und Klammern; leere Reste fallen weg. */
  private static java.util.List<String> argumente(String text)
  {
    java.util.List<String> l = new java.util.ArrayList<String>();
    StringBuilder cur = new StringBuilder();
    boolean str = false;
    int tiefe = 0;
    for (int i = 0; i < text.length(); ++i)
    {
      char c = text.charAt(i);
      if (str)
      {
        cur.append(c);
        if (c == '\\' && i + 1 < text.length())
          cur.append(text.charAt(++i));
        else if (c == '"')
          str = false;
        continue;
      }
      if (c == '"')
        str = true;
      else if (c == '(')
        ++tiefe;
      else if (c == ')')
        --tiefe;
      if (c == ',' && tiefe == 0)
      {
        l.add(cur.toString().trim());
        cur.setLength(0);
        continue;
      }
      cur.append(c);
    }
    if (cur.toString().trim().length() > 0)
      l.add(cur.toString().trim());
    return l;
  }

  public static void main(String[] args) throws Exception
  {
    File dir = new File(args.length > 0 ? args[0] : "plugin/src/hibiscus/auswertung/gui");
    java.util.List<File> htmls = new java.util.ArrayList<File>();
    for (int i = 1; i < args.length; ++i)
      htmls.add(new File(args[i]));
    if (htmls.isEmpty())
    {
      htmls.add(new File("plugin/resources/cockpit/index.html"));
      htmls.add(new File("plugin/resources/berichte/index.html"));
    }

    File[] dateien = dir.listFiles();
    if (dateien == null || dateien.length == 0)
    {
      System.out.println("FEHLER: keine Quelltexte in " + dir);
      System.exit(1);
    }
    for (File f : dateien)
    {
      if (!f.getName().endsWith(".java") || f.getName().equals("HilfeButton.java"))
        continue;
      String[] zeilen = new String(Files.readAllBytes(f.toPath()), StandardCharsets.ISO_8859_1).split("\n");
      for (int i = 0; i < zeilen.length; ++i)
      {
        String t = zeilen[i].trim();
        if (t.startsWith("*") || t.startsWith("//") || t.startsWith("/*"))
          continue;
        if (zeilen[i].contains("new Button(") && !zeilen[i].contains("SWT."))
          pruefe(f.getName() + ":" + (i + 1) + " Knopf ohne Hilfezeile (new Button statt new HilfeButton)", false);
        if (zeilen[i].contains(".addButton(\""))
          pruefe(f.getName() + ":" + (i + 1) + " addButton(\"Name\", ...) ohne Hilfezeile", false);
        if (zeilen[i].contains("new HilfeButton("))
        {
          ++geprueft;
          StringBuilder sb = new StringBuilder(zeilen[i].substring(zeilen[i].indexOf("new HilfeButton(")));
          for (int k = i + 1; k < Math.min(zeilen.length, i + 4); ++k)
            sb.append('\n').append(zeilen[k]);
          // Beschriftung, dann ein nicht leerer Hilfetext (Zeichenkette oder Konstante), dann die Action.
          String text = sb.toString();
          int ende = text.indexOf("open");
          java.util.List<String> teile = argumente(text.substring("new HilfeButton(".length(), ende >= 0 ? ende : text.length()));
          pruefe(f.getName() + ":" + (i + 1) + " HilfeButton ohne Hilfetext", teile.size() >= 2 && !teile.get(1).equals("\"\""));
        }
      }
    }

    for (File html : htmls)
    {
      String seite = new String(Files.readAllBytes(html.toPath()), StandardCharsets.UTF_8);
      Matcher m = Pattern.compile("<button[^>]*>").matcher(seite);
      int hier = 0;
      while (m.find())
      {
        ++geprueft;
        ++hier;
        String tag = m.group();
        Matcher t = Pattern.compile("\\btitle=\"([^\"]*)\"").matcher(tag);
        pruefe("Knopf auf der Seite " + html.getParent().substring(html.getParent().lastIndexOf(File.separatorChar) + 1)
            + " ohne title: " + tag, t.find() && t.group(1).trim().length() > 0);
      }
      pruefe("Seite " + html.getName() + " enthaelt Knoepfe", hier > 0);
    }
    pruefe("es wurden Knoepfe geprueft", geprueft > 10);
    if (fehler > 0)
    {
      System.out.println(fehler + " Fehler");
      System.exit(1);
    }
    System.out.println("HilfeTest: alles in Ordnung (" + geprueft + " Knoepfe geprueft)");
  }
}
