package htw.projekt.stundenplan.backend.dto.notenspiegel;

import htw.projekt.stundenplan.backend.enums.NotenspiegelStatus;

public class NotenspiegelVorschau {
    private String modulnummer;
    private String modulname;
    private String note;
    private String ergebnis;
    private NotenspiegelStatus status;
    private String grund;
    private boolean ausgewaehlt;

    public String getModulnummer() { return modulnummer; }
    public void setModulnummer(String modulnummer) { this.modulnummer = modulnummer; }

    public String getModulname() { return modulname; }
    public void setModulname(String modulname) { this.modulname = modulname; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }

    public String getErgebnis() { return ergebnis; }
    public void setErgebnis(String ergebnis) { this.ergebnis = ergebnis; }

    public NotenspiegelStatus getStatus() { return status; }
    public void setStatus(NotenspiegelStatus status) { this.status = status; }

    public String getGrund() { return grund; }
    public void setGrund(String grund) { this.grund = grund; }

    public boolean isAusgewaehlt() { return ausgewaehlt; }
    public void setAusgewaehlt(boolean ausgewaehlt) { this.ausgewaehlt = ausgewaehlt; }
}

