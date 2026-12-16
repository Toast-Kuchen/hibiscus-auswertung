package hibiscus.auswertung.gui;

/** Men\u00fceintrag "Steuer" im Zweig "myFinance": \u00f6ffnet die Seite des Plugins "Steuer" (Aktion hibiscus.steuer.gui.SteuerOpen). */
public class MenueSteuer extends MenueSeite
{
  /** Jameica legt die Aktion \u00fcber diesen Konstruktor an. */
  public MenueSteuer()
  {
    super("hibiscus.steuer", "Steuer", "hibiscus.steuer.gui.SteuerOpen");
  }
}
