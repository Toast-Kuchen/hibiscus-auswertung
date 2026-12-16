package hibiscus.auswertung.gui;

import java.io.File;

import org.eclipse.swt.SWT;
import org.eclipse.swt.browser.Browser;
import org.eclipse.swt.browser.BrowserFunction;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.program.Program;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Label;

import de.willuhn.jameica.gui.AbstractView;
import de.willuhn.jameica.gui.Action;
import de.willuhn.jameica.gui.GUI;
import de.willuhn.jameica.gui.parts.Button;
import de.willuhn.jameica.gui.parts.ButtonArea;
import de.willuhn.jameica.system.Application;
import de.willuhn.jameica.system.Settings;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import hibiscus.auswertung.AuswertungPlugin;
import hibiscus.auswertung.daten.CockpitDaten;

/**
 * Die Cockpit-Ansicht. Liest die Daten im Hintergrund aus der Hibiscus-Datenbank und zeigt
 * die Auswertungsseite danach im eingebetteten Browser.
 * Steht auf dem System kein eingebetteter Browser zur Verfuegung, erscheint stattdessen
 * ein Hinweis mit einem Knopf, der die Seite im Standardbrowser oeffnet.
 * Koennen die Daten nicht gelesen werden, zeigt die Ansicht mit einem Hinweis die Demo-Daten.
 */
public class CockpitView extends AbstractView
{
  private final static String SETTING_STATE = "cockpit.state";

  private static Settings settings()
  {
    return Application.getPluginLoader().getPlugin(AuswertungPlugin.class).getResources().getSettings();
  }

  /**
   * @see de.willuhn.jameica.gui.AbstractView#bind()
   */
  public void bind() throws Exception
  {
    GUI.getView().setTitle("Cockpit");

    final Composite parent = getParent();
    GridLayout gl = new GridLayout(1, false);
    gl.marginWidth = 0;
    gl.marginHeight = 0;
    parent.setLayout(gl);

    final Label status = new Label(parent, SWT.WRAP);
    status.setText("Die Daten werden aus Hibiscus gelesen \u2026");
    status.setLayoutData(new GridData(GridData.FILL_HORIZONTAL));

    Thread t = new Thread("cockpit-data")
    {
      public void run()
      {
        String json = null;
        String fehler = null;
        File page = null;
        try
        {
          json = CockpitDaten.lade();
        }
        catch (Throwable e)
        {
          Logger.error("unable to read cockpit data", e);
          fehler = e.getClass().getSimpleName() + (e.getMessage() != null ? ": " + e.getMessage() : "");
        }
        try
        {
          page = CockpitPage.write(json, settings().getString(SETTING_STATE, null));
        }
        catch (Throwable e)
        {
          Logger.error("unable to write cockpit page", e);
          fehler = e.getClass().getSimpleName() + (e.getMessage() != null ? ": " + e.getMessage() : "");
        }

        final File file = page;
        final String err = fehler;
        final boolean demo = json == null;
        GUI.getDisplay().asyncExec(new Runnable()
        {
          public void run()
          {
            if (parent.isDisposed())
              return;
            zeige(parent, status, file, err, demo);
          }
        });
      }
    };
    t.setDaemon(true);
    t.start();
  }

  private void zeige(Composite parent, Label status, File page, String fehler, boolean demo)
  {
    if (page == null)
    {
      status.setText("Das Cockpit konnte nicht erstellt werden: " + fehler);
      parent.layout(true);
      return;
    }

    if (demo)
    {
      GUI.getView().setTitle("Cockpit (Demo mit erfundenen Daten)");
      status.setText("Die Daten konnten nicht aus Hibiscus gelesen werden (" + fehler + "). Angezeigt werden erfundene Demo-Daten.");
    }
    else
    {
      status.dispose();
    }

    final String url = page.toURI().toString();
    boolean embedded = false;
    try
    {
      Browser browser = new Browser(parent, SWT.NONE);
      browser.setLayoutData(new GridData(GridData.FILL_BOTH));
      // Die Seite meldet ihre Filter-Einstellungen hierher; Jameica merkt sie sich bis zum naechsten Oeffnen.
      new BrowserFunction(browser, "cockpitSave")
      {
        public Object function(Object[] args)
        {
          try
          {
            if (args != null && args.length > 0 && args[0] instanceof String)
            {
              String v = (String) args[0];
              if (v.length() < 200000 && v.trim().startsWith("{"))
                settings().setAttribute(SETTING_STATE, v);
            }
          }
          catch (Throwable t)
          {
            Logger.warn("unable to save cockpit state: " + t.getMessage());
          }
          return null;
        }
      };
      // Doppelklick auf eine Buchung oder ein Konto: die Seite fragt hier an, Hibiscus oeffnet den Umsatz oder die Umsatzliste.
      // Antwort: null, wenn der Sprung unterwegs ist, sonst ein Hinweis, den die Seite anzeigt.
      new BrowserFunction(browser, "cockpitOeffne")
      {
        public Object function(Object[] args)
        {
          try
          {
            if (args != null && args.length > 1 && args[0] instanceof String && args[1] instanceof Number)
              return CockpitSprung.oeffnen((String) args[0], ((Number) args[1]).intValue());
            return "Dieser Doppelklick wird nicht verstanden.";
          }
          catch (Throwable t)
          {
            Logger.warn("unable to open entry from cockpit: " + t.getMessage());
            return "Der Sprung nach Hibiscus ist fehlgeschlagen.";
          }
        }
      };
      browser.setUrl(url);
      embedded = true;
    }
    catch (Throwable t)
    {
      // Kein eingebetteter Browser verfuegbar (z.B. fehlende WebView2- oder WebKit-Komponente)
      Logger.warn("embedded browser not available, using fallback: " + t.getMessage());
      Label label = new Label(parent, SWT.WRAP);
      label.setText("Der eingebettete Browser ist auf diesem System nicht verf\u00fcgbar.\n"
          + "Das Cockpit kann stattdessen im Standardbrowser ge\u00f6ffnet werden.");
      label.setLayoutData(new GridData(GridData.FILL_HORIZONTAL));
    }

    Action open = new Action()
    {
      public void handleAction(Object context) throws ApplicationException
      {
        if (!Program.launch(url))
          throw new ApplicationException("Der Standardbrowser konnte nicht gestartet werden: " + url);
      }
    };

    try
    {
      ButtonArea buttons = new ButtonArea();
      buttons.addButton(new HilfeButton(embedded ? "Im Standardbrowser \u00f6ffnen" : "Cockpit im Standardbrowser \u00f6ffnen",
          "\u00d6ffnet das Cockpit in deinem Standardbrowser, zum Beispiel f\u00fcr ein gr\u00f6\u00dferes Fenster.", open, null, !embedded));
      buttons.paint(parent);
    }
    catch (Exception e)
    {
      Logger.error("unable to paint buttons", e);
    }
    parent.layout(true);

    Logger.info("cockpit view ready (embedded browser: " + embedded + ", demo: " + demo + ", file: " + page + ")");
  }
}
