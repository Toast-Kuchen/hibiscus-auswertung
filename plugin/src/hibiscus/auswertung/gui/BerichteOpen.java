package hibiscus.auswertung.gui;

import de.willuhn.jameica.gui.Action;
import de.willuhn.jameica.gui.GUI;
import de.willuhn.util.ApplicationException;

/**
 * Oeffnet die Berichte-Ansicht (Eintrag "Berichte" im Zweig myFinance).
 */
public class BerichteOpen implements Action
{
  /**
   * @see de.willuhn.jameica.gui.Action#handleAction(java.lang.Object)
   */
  public void handleAction(Object context) throws ApplicationException
  {
    GUI.startView(BerichteView.class.getName(), context);
  }
}
