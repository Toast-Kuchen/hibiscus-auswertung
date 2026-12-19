package hibiscus.auswertung.gui;

import java.io.File;

import org.eclipse.swt.SWT;
import org.eclipse.swt.browser.Browser;
import org.eclipse.swt.browser.BrowserFunction;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.program.Program;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.FileDialog;
import org.eclipse.swt.widgets.Label;

import de.willuhn.jameica.gui.AbstractView;
import de.willuhn.jameica.gui.Action;
import de.willuhn.jameica.gui.GUI;
import de.willuhn.jameica.gui.parts.ButtonArea;
import de.willuhn.jameica.system.Application;
import de.willuhn.jameica.system.Settings;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import hibiscus.auswertung.AuswertungPlugin;
import hibiscus.auswertung.daten.BerichtDaten;
import hibiscus.auswertung.daten.BerichtDatei;

/**
 * Die Berichte-Ansicht. Liest die Daten im Hintergrund aus der Hibiscus-Datenbank (nur lesend) und zeigt die Berichtsseite danach im
 * eingebetteten Browser. Vorlagen und letzter Zustand merkt Jameica in den Einstellungen dieser Installation (nur auf diesem Rechner,
 * nicht in der Datenbank und nirgendwo sonst). Die Seite ruft vier Funktionen dieser Ansicht:
 * berichtSave (Zustand merken), berichtOeffne (Sprung nach Hibiscus), berichtDatei (Bericht als Datei speichern),
 * berichtDruck (Bericht im Standardbrowser zum Drucken oeffnen).
 */
public class BerichteView extends AbstractView
{
  private final static String SETTING_STATE = "berichte.state";
  private final static String SETTING_DIR = "berichte.dir";

  private static Settings settings()
  {
    return Application.getPluginLoader().getPlugin(AuswertungPlugin.class).getResources().getSettings();
  }

  /**
   * @see de.willuhn.jameica.gui.AbstractView#bind()
   */
  public void bind() throws Exception
  {
    GUI.getView().setTitle("Berichte");

    final Composite parent = getParent();
    GridLayout gl = new GridLayout(1, false);
    gl.marginWidth = 0;
    gl.marginHeight = 0;
    parent.setLayout(gl);

    final Label status = new Label(parent, SWT.WRAP);
    status.setText("Die Daten werden aus Hibiscus gelesen \u2026");
    status.setLayoutData(new GridData(GridData.FILL_HORIZONTAL));

    Thread t = new Thread("berichte-data")
    {
      public void run()
      {
        String json = null;
        String fehler = null;
        File page = null;
        try
        {
          json = BerichtDaten.lade();
        }
        catch (Throwable e)
        {
          Logger.error("unable to read report data", e);
          fehler = e.getClass().getSimpleName() + (e.getMessage() != null ? ": " + e.getMessage() : "");
        }
        try
        {
          page = BerichtePage.write(json, settings().getString(SETTING_STATE, null));
        }
        catch (Throwable e)
        {
          Logger.error("unable to write report page", e);
          fehler = e.getClass().getSimpleName() + (e.getMessage() != null ? ": " + e.getMessage() : "");
        }

        final File file = page;
        final String err = fehler;
        final boolean ohneDaten = json == null;
        GUI.getDisplay().asyncExec(new Runnable()
        {
          public void run()
          {
            if (parent.isDisposed())
              return;
            zeige(parent, status, file, err, ohneDaten);
          }
        });
      }
    };
    t.setDaemon(true);
    t.start();
  }

  private void zeige(Composite parent, Label status, File page, String fehler, boolean ohneDaten)
  {
    if (page == null)
    {
      status.setText("Die Berichte konnten nicht erstellt werden: " + fehler);
      parent.layout(true);
      return;
    }
    if (ohneDaten)
      status.setText("Die Daten konnten nicht aus Hibiscus gelesen werden (" + fehler + ").");
    else
      status.dispose();

    final String url = page.toURI().toString();
    boolean embedded = false;
    try
    {
      Browser browser = new Browser(parent, SWT.NONE);
      browser.setLayoutData(new GridData(GridData.FILL_BOTH));

      // Vorlagen und letzter Zustand: nur in den Einstellungen dieser Installation.
      new BrowserFunction(browser, "berichtSave")
      {
        public Object function(Object[] args)
        {
          try
          {
            if (args != null && args.length > 0 && args[0] instanceof String)
            {
              String v = (String) args[0];
              if (v.length() < 400000 && v.trim().startsWith("{"))
                settings().setAttribute(SETTING_STATE, v);
            }
          }
          catch (Throwable t)
          {
            Logger.warn("unable to save report state: " + t.getMessage());
          }
          return null;
        }
      };

      // Doppelklick auf eine Buchung: Hibiscus oeffnet den Umsatz. Antwort: null oder ein Hinweis fuer die Seite.
      new BrowserFunction(browser, "berichtOeffne")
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
            Logger.warn("unable to open entry from report: " + t.getMessage());
            return "Der Sprung nach Hibiscus ist fehlgeschlagen.";
          }
        }
      };

      // Bericht als Datei speichern (HTML oder CSV): Dateidialog, dann schreiben. Antwort: Hinweis fuer die Seite.
      new BrowserFunction(browser, "berichtDatei")
      {
        public Object function(Object[] args)
        {
          try
          {
            if (args == null || args.length < 3 || !(args[0] instanceof String) || !(args[1] instanceof String) || !(args[2] instanceof String))
              return "Das Speichern wird nicht verstanden.";
            String art = "csv".equals(args[0]) ? "csv" : "html";
            String text = (String) args[2];
            if (text.length() > 60000000)
              return "Der Bericht ist zu gro\u00df zum Speichern.";
            FileDialog fd = new FileDialog(GUI.getShell(), SWT.SAVE);
            fd.setText(art.equals("csv") ? "Bericht als CSV speichern" : "Bericht als HTML speichern");
            fd.setFilterExtensions(new String[] { "*." + art });
            fd.setFileName(BerichtDatei.dateiname((String) args[1], art));
            fd.setOverwrite(true);
            String dir = settings().getString(SETTING_DIR, null);
            if (dir != null && new File(dir).isDirectory())
              fd.setFilterPath(dir);
            String pfad = fd.open();
            if (pfad == null)
              return "Speichern abgebrochen.";
            File f = new File(pfad);
            if (!f.getName().toLowerCase().endsWith("." + art))
              f = new File(f.getParentFile(), f.getName() + "." + art);
            java.nio.file.Files.write(f.toPath(), BerichtDatei.bytes(art, text));
            if (f.getParentFile() != null)
              settings().setAttribute(SETTING_DIR, f.getParentFile().getPath());
            return "Gespeichert: " + f.getPath();
          }
          catch (Throwable t)
          {
            Logger.warn("unable to save report file: " + t.getMessage());
            return "Das Speichern ist fehlgeschlagen: " + t.getMessage();
          }
        }
      };

      // Drucken: der Bericht wird als eigenes Dokument im Standardbrowser geoeffnet; dort erscheint der Druckdialog von Windows
      // (PDF-Drucker, Netzwerkdrucker). Antwort: Hinweis fuer die Seite.
      new BrowserFunction(browser, "berichtDruck")
      {
        public Object function(Object[] args)
        {
          try
          {
            if (args == null || args.length < 1 || !(args[0] instanceof String) || ((String) args[0]).length() > 60000000)
              return "Das Drucken wird nicht verstanden.";
            File f = BerichtePage.schreibeDruck((String) args[0]);
            if (!Program.launch(f.toURI().toString()))
              return "Der Standardbrowser konnte nicht gestartet werden.";
            return "Der Bericht ist im Standardbrowser ge\u00f6ffnet. Dort erscheint der Druckdialog.";
          }
          catch (Throwable t)
          {
            Logger.warn("unable to print report: " + t.getMessage());
            return "Das Drucken ist fehlgeschlagen: " + t.getMessage();
          }
        }
      };

      browser.setUrl(url);
      embedded = true;
    }
    catch (Throwable t)
    {
      Logger.warn("embedded browser not available, using fallback: " + t.getMessage());
      Label label = new Label(parent, SWT.WRAP);
      label.setText("Der eingebettete Browser ist auf diesem System nicht verf\u00fcgbar.\n"
          + "Die Berichte k\u00f6nnen stattdessen im Standardbrowser ge\u00f6ffnet werden. Speichern in Jameica und der Sprung nach Hibiscus gehen dort nicht.");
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
      buttons.addButton(new HilfeButton(embedded ? "Im Standardbrowser \u00f6ffnen" : "Berichte im Standardbrowser \u00f6ffnen",
          "\u00d6ffnet die Berichte in deinem Standardbrowser, zum Beispiel f\u00fcr ein gr\u00f6\u00dferes Fenster. Dort gehen das Speichern in Jameica, das Merken von Vorlagen und der Sprung nach Hibiscus nicht.", open, null, !embedded));
      buttons.paint(parent);
    }
    catch (Exception e)
    {
      Logger.error("unable to paint buttons", e);
    }
    parent.layout(true);

    Logger.info("report view ready (embedded browser: " + embedded + ", without data: " + ohneDaten + ", file: " + page + ")");
  }
}
