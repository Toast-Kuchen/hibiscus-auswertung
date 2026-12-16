package hibiscus.auswertung.gui;

/** Men\u00fceintrag "Importe" im Zweig "myFinance": \u00f6ffnet die Seite des Plugins "Depot" (Aktion hibiscus.depot.gui.ImportOpen). */
public class MenueImporte extends MenueSeite
{
  /** Jameica legt die Aktion \u00fcber diesen Konstruktor an. */
  public MenueImporte()
  {
    super("hibiscus.depot", "Depot und Kontoimporte", "hibiscus.depot.gui.ImportOpen");
  }
}
