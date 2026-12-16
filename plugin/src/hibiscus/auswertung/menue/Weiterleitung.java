package hibiscus.auswertung.menue;

/**
 * \u00d6ffnet aus dem Men\u00fc "myFinance" die Seite eines anderen Plugins (Depot, Bankimport, Steuer). Das Cockpit tr\u00e4gt seit
 * Version 0.11 den ganzen Men\u00fczweig und kennt die Seiten der anderen nur \u00fcber Plugin-Name und Klassenname der Aktion.
 * Fehlt ein Plugin oder passt die Klasse nicht, gibt es eine verst\u00e4ndliche Meldung statt eines Eintrags im Fehlerprotokoll.
 *
 * Die Rechnung kennt Jameica nicht (die Umgebung wird hereingereicht), damit sie ohne Jameica testbar ist.
 */
public final class Weiterleitung
{
  private Weiterleitung()
  {
  }

  /** Was die Weiterleitung von Jameica braucht. */
  public interface Umgebung
  {
    /** @return true, wenn das Plugin installiert und geladen ist. */
    boolean pluginDa(String plugin);

    /**
     * Liefert die Aktion zum Klassennamen.
     * @throws Exception wenn es die Klasse nicht gibt oder sie sich nicht anlegen l\u00e4sst.
     */
    Ziel ziel(String klasse) throws Exception;
  }

  /** Die Aktion des anderen Plugins. */
  public interface Ziel
  {
    void ausfuehren(Object context) throws Exception;
  }

  /** Ein Fehler, dessen Text f\u00fcr den Menschen gedacht ist (erscheint in der Statuszeile von Jameica). */
  public static class Fehler extends Exception
  {
    private static final long serialVersionUID = 1L;

    public Fehler(String text, Throwable ursache)
    {
      super(text, ursache);
    }
  }

  /**
   * \u00d6ffnet die Seite.
   * @param umgebung Jameica (im Test eine Attrappe).
   * @param plugin Name des Plugins laut plugin.xml, zum Beispiel "hibiscus.depot".
   * @param anzeigename Name, wie er in der Meldung stehen soll.
   * @param klasse Klassenname der Aktion im anderen Plugin.
   * @param context wird an die Aktion durchgereicht.
   * @throws Fehler wenn das Plugin fehlt oder die Aktion nicht zu finden ist.
   * @throws Exception was die Aktion selbst wirft, bleibt unver\u00e4ndert.
   */
  public static void oeffnen(Umgebung umgebung, String plugin, String anzeigename, String klasse, Object context)
      throws Exception
  {
    if (!umgebung.pluginDa(plugin))
      throw new Fehler("Das Plugin \"" + anzeigename + "\" ist nicht installiert oder konnte nicht geladen werden. "
          + "Dieser Men\u00fcpunkt braucht es.", null);

    Ziel ziel;
    try
    {
      ziel = umgebung.ziel(klasse);
    }
    catch (Exception e)
    {
      throw new Fehler("Die Seite des Plugins \"" + anzeigename + "\" l\u00e4sst sich nicht \u00f6ffnen (" + klasse
          + " fehlt). Wahrscheinlich ist das Plugin zu alt; bitte alle Plugins aktualisieren.", e);
    }
    catch (LinkageError e)
    {
      throw new Fehler("Die Seite des Plugins \"" + anzeigename + "\" l\u00e4sst sich nicht \u00f6ffnen (" + klasse
          + " passt nicht zu dieser Version). Bitte alle Plugins aktualisieren.", e);
    }

    // Was die Seite selbst meldet, geht unver\u00e4ndert weiter.
    ziel.ausfuehren(context);
  }
}
