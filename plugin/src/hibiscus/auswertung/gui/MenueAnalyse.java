package hibiscus.auswertung.gui;

/** Men\u00fceintrag "Analyse" im Zweig "myFinance": \u00f6ffnet die Seite des Plugins "Depot" (Aktion hibiscus.depot.gui.AnalyseOpen). */
public class MenueAnalyse extends MenueSeite
{
  /** Jameica legt die Aktion \u00fcber diesen Konstruktor an. */
  public MenueAnalyse()
  {
    super("hibiscus.depot", "Depot und Kontoimporte", "hibiscus.depot.gui.AnalyseOpen");
  }
}
