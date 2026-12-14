package hibiscus.auswertung.daten;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Macht aus den gespeicherten Staenden eines Depots eine Wertreihe fuer jeden Tag, damit das Cockpit fuer jedes
 * Datum einen Wert hat (Monatsenden, Beginn und Ende eines gewaehlten Zeitraums).
 *
 * Regeln:
 * - An einem Tag mit gespeichertem Stand gilt dieser Stand.
 * - Zwischen zwei Staenden wird linear nach Tagen interpoliert; bei einer Stufenreihe (Cash, das aus Buchungen gerechnet ist)
 *   gilt stattdessen der Stand davor unveraendert bis zum Tag des naechsten Standes.
 * - Nach dem letzten Stand gilt dieser Wert unveraendert bis heute.
 * - Vor dem ersten Stand ist nichts bekannt: Die Reihe beginnt einen Tag davor mit 0, damit das Depot dort nicht
 *   mitzaehlt. Es wird nichts rueckwaerts hochgerechnet.
 * Die Klasse kennt weder Jameica noch Hibiscus und ist deshalb ohne laufendes Jameica testbar.
 */
public class DepotReihe
{
  /** Ein gespeicherter Stand: Tag (yyyy-MM-dd) und Summe in Euro. */
  public static class Stand
  {
    private final LocalDate tag;
    private final double summe;
    private final boolean rechnerisch;

    /**
     * @param tag der Tag.
     * @param summe die Depotsumme in Euro.
     * @param rechnerisch true bei einem rueckgerechneten Stand (Nachtrag), false bei einem echten Abruf oder einer Eingabe.
     */
    public Stand(LocalDate tag, double summe, boolean rechnerisch)
    {
      this.tag = tag;
      this.summe = summe;
      this.rechnerisch = rechnerisch;
    }

    /** @return der Tag. */
    public LocalDate getTag()
    {
      return this.tag;
    }

    /** @return die Summe in Euro. */
    public double getSumme()
    {
      return this.summe;
    }

    /** @return true bei einem rueckgerechneten Stand. */
    public boolean isRechnerisch()
    {
      return this.rechnerisch;
    }
  }

  /** Das Ergebnis: je Tag ein Wert, dazu Zahlen fuer die Hinweise. */
  public static class Ergebnis
  {
    private final List<LocalDate> tage = new ArrayList<LocalDate>();
    private final List<Double> werte = new ArrayList<Double>();
    private LocalDate erster = null;
    private LocalDate letzter = null;
    private int anzahlStaende = 0;
    private int anzahlRechnerisch = 0;
    private int tageInterpoliert = 0;
    private int tageFortgeschrieben = 0;

    /** @return die Tage aufsteigend; der erste ist der Tag vor dem ersten Stand (Wert 0). */
    public List<LocalDate> getTage()
    {
      return this.tage;
    }

    /** @return die Werte zu {@link #getTage()}. */
    public List<Double> getWerte()
    {
      return this.werte;
    }

    /** @return der Tag des ersten Standes. */
    public LocalDate getErster()
    {
      return this.erster;
    }

    /** @return der Tag des letzten Standes. */
    public LocalDate getLetzter()
    {
      return this.letzter;
    }

    /** @return wie viele Staende es gibt. */
    public int getAnzahlStaende()
    {
      return this.anzahlStaende;
    }

    /** @return wie viele davon rueckgerechnet sind (Nachtrag). */
    public int getAnzahlRechnerisch()
    {
      return this.anzahlRechnerisch;
    }

    /** @return wie viele Tage zwischen zwei Staenden interpoliert wurden. */
    public int getTageInterpoliert()
    {
      return this.tageInterpoliert;
    }

    /** @return wie viele Tage nach dem letzten Stand mit dessen Wert fortgeschrieben wurden. */
    public int getTageFortgeschrieben()
    {
      return this.tageFortgeschrieben;
    }

    /** @return der Wert des letzten Standes. */
    public double getLetzterWert()
    {
      return this.werte.get(this.werte.size() - 1).doubleValue();
    }
  }

  /**
   * Berechnet die Tagesreihe.
   * @param staende die Staende, aufsteigend nach Tag, je Tag hoechstens einer; leer ergibt null.
   * @param heute der letzte Tag der Reihe (wenn der letzte Stand aelter ist, wird er bis hierher fortgeschrieben).
   * @return die Reihe oder null, wenn es keinen Stand gibt.
   */
  public static Ergebnis berechne(List<Stand> staende, LocalDate heute)
  {
    return berechne(staende, heute, false);
  }

  /**
   * Berechnet die Tagesreihe, wahlweise als Stufenreihe.
   * @param staende die Staende, aufsteigend nach Tag, je Tag hoechstens einer; leer ergibt null.
   * @param heute der letzte Tag der Reihe (wenn der letzte Stand aelter ist, wird er bis hierher fortgeschrieben).
   * @param stufen true: zwischen zwei Staenden gilt der Wert des frueheren unveraendert (ein Guthaben, das nur an Buchungstagen
   *          springt); false: lineare Interpolation (ein Depotwert, der sich laufend aendert).
   * @return die Reihe oder null, wenn es keinen Stand gibt.
   */
  public static Ergebnis berechne(List<Stand> staende, LocalDate heute, boolean stufen)
  {
    if (staende == null || staende.size() == 0)
      return null;
    Ergebnis e = new Ergebnis();
    e.anzahlStaende = staende.size();
    for (Stand s : staende)
    {
      if (s.rechnerisch)
        e.anzahlRechnerisch++;
    }
    Stand erster = staende.get(0);
    Stand letzter = staende.get(staende.size() - 1);
    e.erster = erster.tag;
    e.letzter = letzter.tag;

    e.tage.add(erster.tag.minusDays(1));
    e.werte.add(Double.valueOf(0d));

    int naechster = 0; // Index des ersten Standes, der nicht vor dem laufenden Tag liegt
    LocalDate ende = heute != null && heute.isAfter(letzter.tag) ? heute : letzter.tag;
    for (LocalDate d = erster.tag; !d.isAfter(ende); d = d.plusDays(1))
    {
      while (naechster < staende.size() - 1 && staende.get(naechster).tag.isBefore(d))
        naechster++;
      double w;
      Stand s = staende.get(naechster);
      if (!d.isAfter(letzter.tag))
      {
        if (s.tag.equals(d))
          w = s.summe;
        else
        {
          // zwischen dem Stand davor und diesem Stand
          Stand davor = staende.get(naechster - 1);
          if (stufen)
            w = davor.summe;
          else
          {
            long gesamt = ChronoUnit.DAYS.between(davor.tag, s.tag);
            long bis = ChronoUnit.DAYS.between(davor.tag, d);
            w = davor.summe + (s.summe - davor.summe) * ((double) bis / (double) gesamt);
          }
          e.tageInterpoliert++;
        }
      }
      else
      {
        w = letzter.summe;
        e.tageFortgeschrieben++;
      }
      e.tage.add(d);
      e.werte.add(Double.valueOf(Math.round(w * 100d) / 100d));
    }
    return e;
  }
}
