package hibiscus.auswertung.gui;

import de.willuhn.jameica.gui.GUI;
import de.willuhn.jameica.hbci.Settings;
import de.willuhn.jameica.hbci.gui.action.KontoauszugList;
import de.willuhn.jameica.hbci.gui.action.UmsatzDetail;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.hbci.rmi.Umsatz;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import hibiscus.auswertung.menue.Sprung;

/**
 * Doppelklick auf der Cockpit-Seite: springt in Hibiscus zum Umsatz oder zur Umsatzliste eines Kontos, bei Depots auf die Seite
 * des Depot-Plugins. Was geht und was nicht, entscheidet {@link Sprung} (ohne Jameica getestet); hier steht nur, was Jameica
 * dazu braucht.
 *
 * Die Seite ruft das aus dem eingebetteten Browser heraus auf. Der Wechsel der Ansicht zerst\u00f6rt diesen Browser, deshalb
 * geschieht er erst, wenn der Aufruf der Seite zur\u00fcck ist (asyncExec); Fehler stehen dann in der Statuszeile von Jameica.
 */
final class CockpitSprung
{
  private CockpitSprung()
  {
  }

  /**
   * @param art "umsatz" oder "konto".
   * @param id Nummer der Buchung oder des Kontos, wie die Seite sie kennt.
   * @return ein Hinweis f\u00fcr die Seite, wenn der Sprung nicht m\u00f6glich ist, sonst null (der Sprung ist dann unterwegs).
   */
  static String oeffnen(String art, int id)
  {
    final Sprung.Ergebnis e = Sprung.pruefe(art, id);
    if (e.ziel == Sprung.Ziel.HINWEIS)
      return e.hinweis;

    GUI.getDisplay().asyncExec(new Runnable()
    {
      public void run()
      {
        try
        {
          springe(e);
        }
        catch (ApplicationException ae)
        {
          GUI.getStatusBar().setErrorText(ae.getMessage());
        }
        catch (Throwable t)
        {
          Logger.error("hibiscus.auswertung: unable to open " + e.ziel + " " + e.id, t);
          GUI.getStatusBar().setErrorText("Der Sprung nach Hibiscus ist fehlgeschlagen (" + t.getClass().getSimpleName()
              + (t.getMessage() != null ? ": " + t.getMessage() : "") + ").");
        }
      }
    });
    return null;
  }

  private static void springe(Sprung.Ergebnis e) throws Exception
  {
    switch (e.ziel)
    {
      case UMSATZ:
      {
        Umsatz u = (Umsatz) Settings.getDBService().createObject(Umsatz.class, String.valueOf(e.id));
        // Hibiscus w\u00e4hlt selbst: bei einem Offline-Konto die Bearbeitungsmaske, sonst die Detailansicht
        new UmsatzDetail().handleAction(u);
        break;
      }
      case KONTO:
      {
        Konto k = (Konto) Settings.getDBService().createObject(Konto.class, String.valueOf(e.id));
        new KontoauszugList().handleAction(k);
        break;
      }
      case DEPOT:
        // dieselbe Seite wie im Men\u00fc "Depot und Kontoimporte"; fehlt das Plugin, kommt dessen Hinweis
        new MenueDepot().handleAction(null);
        break;
      default:
        break;
    }
  }
}
