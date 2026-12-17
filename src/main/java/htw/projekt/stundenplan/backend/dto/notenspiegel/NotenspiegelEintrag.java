package htw.projekt.stundenplan.backend.dto.notenspiegel;

public class NotenspiegelEintrag {
        private String modulnummer;
        private String modulname;
        private String note;
        private String ergebnis;

        public String getModulnummer() { return modulnummer; }
        public void setModulnummer(String modulnummer) { this.modulnummer = modulnummer; }

        public String getModulname() { return modulname; }
        public void setModulname(String modulname) { this.modulname = modulname; }

        public String getNote() { return note; }
        public void setNote(String note) { this.note = note; }

        public String getErgebnis() { return ergebnis; }
        public void setErgebnis(String ergebnis) { this.ergebnis = ergebnis; }
    }

