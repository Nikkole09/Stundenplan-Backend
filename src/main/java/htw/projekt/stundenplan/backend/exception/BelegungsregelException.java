package htw.projekt.stundenplan.backend.exception;

// Fehler bei nicht erfüllten Belegungsvoraussetzungen.
public class BelegungsregelException extends RuntimeException {

    public BelegungsregelException(String message) {
        super(message);
    }
}