package htw.projekt.stundenplan.backend.dto.notenspiegel;

public class NotenspiegelErgebnis {
    private int anzahlImportiert;
    private int neueLp;
    private double neuerDurchschnitt;

    public int getAnzahlImportiert() { return anzahlImportiert; }
    public void setAnzahlImportiert(int anzahlImportiert) { this.anzahlImportiert = anzahlImportiert; }

    public int getNeueLp() { return neueLp; }
    public void setNeueLp(int neueLp) { this.neueLp = neueLp; }

    public double getNeuerDurchschnitt() { return neuerDurchschnitt; }
    public void setNeuerDurchschnitt(double neuerDurchschnitt) { this.neuerDurchschnitt = neuerDurchschnitt; }
}

