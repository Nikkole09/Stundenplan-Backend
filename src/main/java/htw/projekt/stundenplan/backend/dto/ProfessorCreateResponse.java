package htw.projekt.stundenplan.backend.dto;

/**
 * Funktion:
 * Dieses DTO enthält die ID des neu erstellten
 * Professorenkontos und das generierte Initialpasswort.
 *
 * Das Initialpasswort wird einmalig bei erfolgreicher
 * Kontoerstellung an die Administratorin zurückgegeben.
 *
 * In der Datenbank wird weiterhin ausschließlich
 * der Passwort-Hash gespeichert.
 *
 * @author Nicole Eisner
 */


public class ProfessorCreateResponse {

    // ID des erstellten Professorenkontos
    private final Long id;

    // Generiertes Initialpasswort
    private final String initialPassword;

    /**
     * Erstellt die Antwort nach erfolgreicher Kontoerstellung.
     *
     * @param id ID des Professorenkontos
     * @param initialPassword Generiertes Initialpasswort
     */
    public ProfessorCreateResponse(Long id, String initialPassword) {
        this.id = id;
        this.initialPassword = initialPassword;
    }

    /** Gibt die ID des Professorenkontos zurück. */
    public Long getId() {
        return id;
    }

    /** Gibt das generierte Initialpasswort zurück. */
    public String getInitialPassword() {
        return initialPassword;
    }
}