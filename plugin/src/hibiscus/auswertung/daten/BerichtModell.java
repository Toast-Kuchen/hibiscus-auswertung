package hibiscus.auswertung.daten;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Die Daten der Berichte, wie sie aus Hibiscus gelesen werden (BerichtDaten), bevor sie als JSON fuer die Seite aufbereitet werden
 * (BerichtJson). Die Klasse kennt weder Jameica noch eine Datenbank, damit die Aufbereitung ohne Jameica getestet werden kann.
 */
public class BerichtModell
{
  /** Ein Konto mit Umsaetzen. */
  public static class Konto
  {
    public int id;
    public String name = "";
    /** IBAN, sonst Kontonummer; wird beim Aufbereiten lesbar gruppiert. */
    public String nr = "";
    /** Der aktuelle Saldo in Hibiscus; daraus und aus den Umsaetzen ergibt sich der Saldo am Anfang. */
    public double aktuell;
    public List<Buchung> buchungen = new ArrayList<Buchung>();
  }

  /** Eine Kategorie aus Hibiscus. */
  public static class Kat
  {
    public int id;
    public String name = "";
    /** Nummer der Oberkategorie, null auf oberster Ebene. */
    public Integer parent;
    /** true, wenn die Kategorie (oder eine Oberkategorie) in Hibiscus von Auswertungen ausgeschlossen ist: Umbuchung. */
    public boolean umb;
  }

  /** Ein Umsatz. */
  public static class Buchung
  {
    public int id;
    /** Buchungsdatum, yyyy-MM-dd. */
    public String buch = "";
    /** Valuta, yyyy-MM-dd; leer, wenn Hibiscus keine kennt. */
    public String val = "";
    public double betrag;
    public String emp = "";
    public String vwz = "";
    /** Kontonummer oder IBAN des Gegenkontos; leer, wenn keine bekannt ist. */
    public String gk = "";
    /** Nummer der Kategorie, null ohne Kategorie. */
    public Integer kat;
  }

  /** Heutiges Datum, yyyy-MM-dd. */
  public String stand = "";
  public List<Konto> konten = new ArrayList<Konto>();
  public List<Kat> kategorien = new ArrayList<Kat>();
  /** Steuer-Zuordnung je Kategorie; null oder leer, wenn das Steuer-Plugin nichts liefert. */
  public Map<Integer, SteuerPosten.Info> steuer;
  /** Zeilen fuer "Hinweise zu den Daten". */
  public List<String> hinweise = new ArrayList<String>();
}
