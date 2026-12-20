package htw.projekt.stundenplan.backend.dto;

import htw.projekt.stundenplan.backend.enums.Rolle;

/**
 * Funktion:
 * Enthält die benötigten Daten eines Benutzerkontos
 * für die Kontenübersicht im Admin-Bereich.
 *
 * Passwörter, Passwort-Hashes, Tokens und weitere
 * nicht benötigte Daten werden nicht zurückgegeben.
 *
 * @author Nicole Eisner
 */
public class BenutzerkontoResponse {

    // Benötigte Daten für die Kontenübersicht
    private final Long id;
    private final String name;
    private final String email;
    private final Rolle rolle;

    // Übernimmt die Daten des Benutzerkontos
    public BenutzerkontoResponse(
            Long id,
            String name,
            String email,
            Rolle rolle) {

        this.id = id;
        this.name = name;
        this.email = email;
        this.rolle = rolle;
    }

    // Gibt die einzelnen Kontodaten zurück
    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public Rolle getRolle() {
        return rolle;
    }
}