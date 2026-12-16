package hibiscus.auswertung.menue;

/**
 * Entscheidet, wohin ein Doppelklick auf der Cockpit-Seite f\u00fchrt: in den Umsatz oder die Umsatzliste in Hibiscus, auf die Seite des
 * Depot-Plugins oder nirgendwohin (dann mit einem Hinweis f\u00fcr die Statuszeile der Seite).
 *
 * Die Seite kennt nur Nummern. Hibiscus-Ums\u00e4tze und Hibiscus-Konten haben kleine Nummern; die Pseudo-Konten f\u00fcr Depots und
 * Depot-Cash und die Buchungen des Depot-Cash liegen weit dar\u00fcber (siehe CockpitDaten und DepotLeser), damit nie eine Nummer
 * von Hibiscus getroffen wird. Die Rechnung kennt Jameica nicht und ist ohne Jameica testbar.
 */
public final class Sprung
{
  /** Ab dieser Nummer stehen Buchungen des Depot-Cash (CockpitDaten.ID_CASH_BUCHUNG); darunter sind es Umsatznummern von Hibiscus. */
  public static final int ERSTE_CASH_BUCHUNG = 1500000000;

  /** Ab dieser Nummer stehen Depots und Depot-Cash als Pseudo-Konten (DepotLeser); darunter sind es Konten von Hibiscus. */
  public static final int ERSTES_PSEUDO_KONTO = 1000000;

  /** Wohin der Sprung geht. */
  public enum Ziel
  {
    /** Der Umsatz mit dieser Nummer in Hibiscus (Bearbeiten bei Offline-Konten, sonst die Detailansicht). */
    UMSATZ,
    /** Die Umsatzliste des Kontos mit dieser Nummer in Hibiscus. */
    KONTO,
    /** Die Seite des Depot-Plugins. */
    DEPOT,
    /** Kein Sprung m\u00f6glich; der Text steht in {@link Ergebnis#hinweis}. */
    HINWEIS
  }

  /** Ergebnis der Pr\u00fcfung. */
  public static final class Ergebnis
  {
    public final Ziel ziel;
    public final int id;
    public final String hinweis;

    Ergebnis(Ziel ziel, int id, String hinweis)
    {
      this.ziel = ziel;
      this.id = id;
      this.hinweis = hinweis;
    }
  }

  private Sprung()
  {
  }

  /**
   * @param art "umsatz" f\u00fcr eine Buchung, "konto" f\u00fcr ein Konto der Kontenliste.
   * @param id Nummer der Buchung oder des Kontos, wie sie die Seite kennt.
   * @return wohin der Doppelklick f\u00fchrt.
   */
  public static Ergebnis pruefe(String art, int id)
  {
    if ("umsatz".equals(art))
    {
      if (id >= ERSTE_CASH_BUCHUNG)
        return hinweis("Diese Buchung geh\u00f6rt zum Depot-Cash und steht nur in den Daten des Depot-Plugins, nicht als Umsatz in Hibiscus.");
      if (id <= 0)
        return hinweis("Zu dieser Buchung ist keine Nummer in Hibiscus bekannt.");
      return new Ergebnis(Ziel.UMSATZ, id, null);
    }
    if ("konto".equals(art))
    {
      if (id >= ERSTES_PSEUDO_KONTO)
        return new Ergebnis(Ziel.DEPOT, id, null);
      if (id <= 0)
        return hinweis("Zu diesem Konto ist keine Nummer in Hibiscus bekannt.");
      return new Ergebnis(Ziel.KONTO, id, null);
    }
    return hinweis("Dieser Doppelklick wird nicht verstanden.");
  }

  private static Ergebnis hinweis(String text)
  {
    return new Ergebnis(Ziel.HINWEIS, -1, text);
  }
}
