package hibiscus.auswertung.gui;

/** Men\u00fceintrag "Banken und Depot-Cash" im Zweig "myFinance": \u00f6ffnet die Seite des Plugins "Bankimport" (Aktion hibiscus.bankimport.gui.BankimportOpen). */
public class MenueBankimport extends MenueSeite
{
  /** Jameica legt die Aktion \u00fcber diesen Konstruktor an. */
  public MenueBankimport()
  {
    super("hibiscus.bankimport", "Banken und Depot-Cash", "hibiscus.bankimport.gui.BankimportOpen");
  }
}
