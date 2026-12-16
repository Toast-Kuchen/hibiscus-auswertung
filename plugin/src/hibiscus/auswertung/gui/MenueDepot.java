package hibiscus.auswertung.gui;

/** Men\u00fceintrag "Depot und Kontoimporte" im Zweig "myFinance": \u00f6ffnet die Seite des Plugins "Depot" (Aktion hibiscus.depot.gui.DepotOpen). */
public class MenueDepot extends MenueSeite
{
  /** Jameica legt die Aktion \u00fcber diesen Konstruktor an. */
  public MenueDepot()
  {
    super("hibiscus.depot", "Depot und Kontoimporte", "hibiscus.depot.gui.DepotOpen");
  }
}
