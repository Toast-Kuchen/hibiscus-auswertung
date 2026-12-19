package hibiscus.auswertung.daten;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import de.willuhn.datasource.GenericObjectNode;
import de.willuhn.datasource.rmi.DBIterator;
import de.willuhn.jameica.hbci.Settings;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.hbci.rmi.KontoType;
import de.willuhn.jameica.hbci.rmi.Umsatz;
import de.willuhn.jameica.hbci.rmi.UmsatzTyp;
import de.willuhn.jameica.hbci.server.UmsatzTypUtil;
import de.willuhn.logging.Logger;

/**
 * Liest Konten, Umsaetze und Kategorien fuer die Berichte (nur lesend) aus der Hibiscus-Datenbank und liefert sie als JSON
 * (Aufbereitung in {@link BerichtJson}).
 *
 * Gegenueber dem Cockpit (CockpitDaten) gilt:
 * - Die Berichte brauchen mehr Angaben je Umsatz: Valuta, Konto- oder IBAN-Nummer des Kontos und des Gegenkontos.
 * - Umbuchungen behalten ihre Kategorie und sind als solche gekennzeichnet (umb), statt die Kategorie zu verlieren. Ob sie im Bericht
 *   stehen, entscheidet die Auswahl auf der Seite.
 * - Es gibt nur echte Hibiscus-Konten mit Umsaetzen. Depotbestaende und das Cash der Depots (Depot-Plugin) fehlen hier bewusst.
 * - Die Konten werden gleich ausgewaehlt wie im Cockpit: deaktivierte, Spiegel-Konten (siehe SpiegelKonten) und die Wertpapier- und
 *   Fondsdepots von Hibiscus fehlen; Umsaetze mit dem Kommentar "DepotViewer" zaehlen nicht.
 * - Die Zuordnung der Kategorien zu Steuer-Posten steht in den Tabellen des Steuer-Plugins (SteuerPosten, nur gelesen).
 */
public class BerichtDaten
{
  /**
   * Liest die Daten und liefert sie als JSON-Text.
   * @return JSON.
   * @throws Exception
   */
  public static String lade() throws Exception
  {
    long t0 = System.currentTimeMillis();
    SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd");
    BerichtModell m = new BerichtModell();
    m.stand = df.format(new Date());

    // Kategorien (alle, auch die ausgeschlossenen), samt Haeckchen "In Auswertungen ignorieren"
    Set<Integer> mitHaken = new HashSet<Integer>();
    Map<Integer, Integer> eltern = new HashMap<Integer, Integer>();
    DBIterator<UmsatzTyp> kit = UmsatzTypUtil.getAll();
    while (kit.hasNext())
    {
      UmsatzTyp ut = kit.next();
      BerichtModell.Kat k = new BerichtModell.Kat();
      k.id = Integer.parseInt(ut.getID());
      k.name = CockpitDaten.nz(ut.getName());
      GenericObjectNode p = ut.getParent();
      k.parent = p == null ? null : Integer.valueOf(Integer.parseInt(p.getID()));
      try
      {
        if (ut.hasFlag(UmsatzTyp.FLAG_SKIP_REPORTS))
          mitHaken.add(Integer.valueOf(k.id));
      }
      catch (Throwable t)
      {
        // aeltere Hibiscus-Version ohne das Haekchen: Umbuchungen sind dann nicht erkennbar
        m.hinweise.add("Das H\u00e4kchen \u201eIn Auswertungen ignorieren\u201c ist in dieser Hibiscus-Version nicht lesbar; Umbuchungen sind nicht erkennbar.");
        mitHaken.clear();
      }
      m.kategorien.add(k);
    }
    Set<Integer> bekannt = new HashSet<Integer>();
    for (BerichtModell.Kat k : m.kategorien)
      bekannt.add(Integer.valueOf(k.id));
    for (BerichtModell.Kat k : m.kategorien)
    {
      // Oberkategorie, die es nicht (mehr) gibt: wie Hibiscus als oberste Ebene behandeln
      if (k.parent != null && !bekannt.contains(k.parent))
        k.parent = null;
      eltern.put(Integer.valueOf(k.id), k.parent);
    }
    Set<Integer> ausgeschlossen = Ausschluss.berechne(eltern, mitHaken);
    for (BerichtModell.Kat k : m.kategorien)
      k.umb = ausgeschlossen.contains(Integer.valueOf(k.id));

    // Konten und Umsaetze
    Set<Integer> spiegel = SpiegelKonten.lese(CockpitDaten.abfrage());
    int anzDeaktiviert = 0, anzSpiegel = 0, anzDepots = 0, anzOhneDatum = 0, anzDepotViewer = 0, anzKatFehler = 0, anzUmsaetze = 0;
    DBIterator<Konto> konIt = Settings.getDBService().createList(Konto.class);
    konIt.setOrder("ORDER BY id");
    while (konIt.hasNext())
    {
      Konto konto = konIt.next();
      int id = Integer.parseInt(konto.getID());
      if (konto.hasFlag(Konto.FLAG_DISABLED))
      {
        ++anzDeaktiviert;
        continue;
      }
      if (spiegel.contains(Integer.valueOf(id)))
      {
        ++anzSpiegel;
        continue;
      }
      KontoType kt = null;
      try
      {
        kt = KontoType.find(konto.getAccountType());
      }
      catch (Throwable t)
      {
        // Kontotyp unbekannt: als normales Konto behandeln
      }
      if (kt == KontoType.WERTPAPIERDEPOT || kt == KontoType.FONDSDEPOT)
      {
        ++anzDepots;
        continue;
      }

      BerichtModell.Konto c = new BerichtModell.Konto();
      c.id = id;
      String name = konto.getBezeichnung();
      if (name == null || name.trim().length() == 0)
        name = ((konto.getName() == null ? "" : konto.getName() + " ") + (konto.getKontonummer() == null ? "" : konto.getKontonummer())).trim();
      c.name = name.length() == 0 ? "Konto " + id : name;
      String iban = konto.getIban();
      c.nr = iban != null && iban.trim().length() > 0 ? iban : CockpitDaten.nz(konto.getKontonummer());
      c.aktuell = konto.getSaldo();

      DBIterator<Umsatz> ul = Settings.getDBService().createList(Umsatz.class);
      ul.addFilter("konto_id = ?", Integer.valueOf(id));
      ul.setOrder("ORDER BY datum,id");
      while (ul.hasNext())
      {
        Umsatz u = ul.next();
        String kom = u.getKommentar();
        if (kom != null && kom.toLowerCase(Locale.ROOT).contains("depotviewer"))
        {
          ++anzDepotViewer;
          continue;
        }
        Date d = u.getDatum();
        if (d == null)
        {
          ++anzOhneDatum;
          continue;
        }
        BerichtModell.Buchung b = new BerichtModell.Buchung();
        b.id = Integer.parseInt(u.getID());
        b.buch = df.format(d);
        Date v = u.getValuta();
        b.val = v == null ? "" : df.format(v);
        b.betrag = u.getBetrag();
        b.emp = CockpitDaten.nz(u.getGegenkontoName());
        b.vwz = CockpitDaten.zweck(u);
        b.gk = CockpitDaten.nz(u.getGegenkontoNummer());
        try
        {
          UmsatzTyp ut = u.getUmsatzTyp();
          if (ut != null)
            b.kat = Integer.valueOf(Integer.parseInt(ut.getID()));
        }
        catch (Exception e)
        {
          ++anzKatFehler;
        }
        c.buchungen.add(b);
        ++anzUmsaetze;
      }
      m.konten.add(c);
    }

    // Zuordnung zu Steuer-Posten (nur gelesen; leer, wenn das Steuer-Plugin fehlt)
    m.steuer = SteuerPosten.lese(CockpitDaten.abfrage());

    if (anzDeaktiviert > 0)
      m.hinweise.add(anzDeaktiviert + " deaktivierte(s) Konto/Konten fehlen.");
    if (anzSpiegel > 0)
      m.hinweise.add(anzSpiegel + " Spiegel-Konto/Konten des Depot-Plugins fehlen (ihr Saldo ist eine Kopie).");
    if (anzDepots > 0)
      m.hinweise.add(anzDepots + " Wertpapier- oder Fondsdepot(s) von Hibiscus haben keine Ums\u00e4tze und fehlen.");
    if (anzDepotViewer > 0)
      m.hinweise.add(anzDepotViewer + " vom DepotViewer erzeugte Ums\u00e4tze z\u00e4hlen nicht.");
    if (anzOhneDatum > 0)
      m.hinweise.add(anzOhneDatum + " Ums\u00e4tze ohne Datum fehlen.");
    if (anzKatFehler > 0)
      m.hinweise.add("Bei " + anzKatFehler + " Ums\u00e4tzen war die Kategorie nicht lesbar; sie gelten als ohne Kategorie.");
    m.hinweise.add("Das Cash und die Best\u00e4nde der Depots (Depot-Plugin) stehen in den Berichten nicht.");
    if (m.steuer == null || m.steuer.isEmpty())
      m.hinweise.add("Keine Steuer-Zuordnung gefunden: Das Steuer-Plugin fehlt, ist zu alt oder seine Seite war noch nie offen. Der Steuerbericht bleibt leer.");

    Logger.info("berichte data built: " + m.konten.size() + " accounts, " + anzUmsaetze + " bookings, " + (System.currentTimeMillis() - t0) + " ms");
    return BerichtJson.baue(m);
  }
}
