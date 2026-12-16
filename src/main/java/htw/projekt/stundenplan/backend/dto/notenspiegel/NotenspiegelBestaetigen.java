package htw.projekt.stundenplan.backend.dto.notenspiegel;

import java.util.List;

public class NotenspiegelBestaetigen {
        private List<String> modulnummern;
        private boolean konflikteUeberschreiben;

        public List<String> getModulnummern() { return modulnummern; }
        public void setModulnummern(List<String> modulnummern) { this.modulnummern = modulnummern; }

        public boolean isKonflikteUeberschreiben() { return konflikteUeberschreiben; }
        public void setKonflikteUeberschreiben(boolean konflikteUeberschreiben) { this.konflikteUeberschreiben = konflikteUeberschreiben; }
    }

