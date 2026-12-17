package htw.projekt.stundenplan.backend.dto.notenspiegel;

import java.util.List;

public class NotenspiegelBestaetigen {
    private List<NotenspiegelVorschau> eintraege; // Die ganze Vorschau-Liste mit Note + Ergebnis + Haken
    private boolean konflikteUeberschreiben; // true = KONFLIKT auch speichern, false = KONFLIKT nicht speichern

    public List<NotenspiegelVorschau> getEintraege() { return eintraege; }
    public void setEintraege(List<NotenspiegelVorschau> eintraege) { this.eintraege = eintraege; }

    public boolean isKonflikteUeberschreiben() { return konflikteUeberschreiben; }
    public void setKonflikteUeberschreiben(boolean konflikteUeberschreiben) { this.konflikteUeberschreiben = konflikteUeberschreiben; }
}