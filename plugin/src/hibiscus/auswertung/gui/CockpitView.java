package hibiscus.auswertung.gui;

import java.io.File;

import org.eclipse.swt.SWT;
import org.eclipse.swt.browser.Browser;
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
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;

/**
 * Die Cockpit-Ansicht. Zeigt die Auswertungsseite im eingebetteten Browser.
 * Steht auf dem System kein eingebetteter Browser zur Verfuegung, erscheint stattdessen
 * ein Hinweis mit einem Knopf, der die Seite im Standardbrowser oeffnet.
 */
public class CockpitView extends AbstractView
{
  /**
   * @see de.willuhn.jameica.gui.AbstractView#bind()
   */
  public void bind() throws Exception
  {
    GUI.getView().setTitle("Cockpit (Demo mit erfundenen Daten)");

    final File page = CockpitPage.write();
    final String url = page.toURI().toString();

    Composite parent = getParent();
    GridLayout gl = new GridLayout(1, false);
    gl.marginWidth = 0;
    gl.marginHeight = 0;
    parent.setLayout(gl);

    boolean embedded = false;
    try
    {
      Browser browser = new Browser(parent, SWT.NONE);
      browser.setLayoutData(new GridData(GridData.FILL_BOTH));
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

    ButtonArea buttons = new ButtonArea();
    buttons.addButton(new Button(embedded ? "Im Standardbrowser \u00f6ffnen" : "Cockpit im Standardbrowser \u00f6ffnen", open, null, !embedded));
    buttons.paint(parent);

    Logger.info("cockpit view ready (embedded browser: " + embedded + ", file: " + page + ")");
  }
}
