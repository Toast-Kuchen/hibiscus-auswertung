package hibiscus.auswertung.gui;

import de.willuhn.jameica.gui.Action;
import de.willuhn.jameica.plugin.Manifest;
import de.willuhn.jameica.system.Application;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import hibiscus.auswertung.menue.Weiterleitung;

/**
 * Basis der Men\u00fceintr\u00e4ge im Zweig "myFinance", die eine Seite eines anderen Plugins \u00f6ffnen. Das Cockpit h\u00e4lt seit 0.11 den
 * ganzen Zweig; die Aktionen der anderen Plugins (zum Beispiel DepotOpen) bleiben dort und werden \u00fcber den gemeinsamen
 * Klassenlader von Jameica gefunden. Ist das Plugin nicht da, erscheint ein Hinweis statt eines Fehlers.
 */
public abstract class MenueSeite implements Action
{
  private final String plugin;
  private final String anzeigename;
  private final String klasse;

  /**
   * @param plugin Name des Plugins laut plugin.xml.
   * @param anzeigename Name in der Meldung, wenn es fehlt.
   * @param klasse Klassenname der Aktion im anderen Plugin.
   */
  protected MenueSeite(String plugin, String anzeigename, String klasse)
  {
    this.plugin = plugin;
    this.anzeigename = anzeigename;
    this.klasse = klasse;
  }

  /**
   * @see de.willuhn.jameica.gui.Action#handleAction(java.lang.Object)
   */
  public void handleAction(Object context) throws ApplicationException
  {
    try
    {
      Weiterleitung.oeffnen(new Jameica(), this.plugin, this.anzeigename, this.klasse, context);
    }
    catch (ApplicationException e)
    {
      throw e;
    }
    catch (Weiterleitung.Fehler e)
    {
      if (e.getCause() != null)
        Logger.warn("cannot open " + this.klasse + ": " + e.getCause());
      throw new ApplicationException(e.getMessage());
    }
    catch (Exception e)
    {
      Logger.error("error while opening " + this.klasse, e);
      throw new ApplicationException("Die Seite des Plugins \"" + this.anzeigename + "\" konnte nicht ge\u00f6ffnet werden: " + e.getMessage());
    }
  }

  /** Die echte Umgebung: Plugin-Verwaltung und Klassenlader von Jameica. */
  private static class Jameica implements Weiterleitung.Umgebung
  {
    public boolean pluginDa(String name)
    {
      Manifest mf = Application.getPluginLoader().getManifestByName(name);
      return mf != null && mf.isLoaded();
    }

    public Weiterleitung.Ziel ziel(String name) throws Exception
    {
      final Action aktion = (Action) Application.getClassLoader().load(name).getDeclaredConstructor().newInstance();
      return new Weiterleitung.Ziel()
      {
        public void ausfuehren(Object context) throws Exception
        {
          aktion.handleAction(context);
        }
      };
    }
  }
}
