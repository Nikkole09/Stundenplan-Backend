package htw.projekt.stundenplan.backend.enums;

// Definiert die verfügbaren Studientempi und ihre Standard-LP.
public enum Studientempo {
    SCHNELL(40),
    REGULAER(30),
    ENTSPANNT(20);

    private final int standerdLp;

    Studientempo(int standardLp){
        this.standerdLp = standardLp;
    }

    public int getStandardLp(){
        return standerdLp;
    }
}
