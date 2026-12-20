package htw.projekt.stundenplan.backend.service;

import java.util.List;

import htw.projekt.stundenplan.backend.dto.BenutzerkontoResponse;

/**
 * Funktion:
 * Definiert die Funktionen zur administrativen
 * Verwaltung bestehender Benutzerkonten.
 *
 * @author Nicole Eisner
 */
public interface BenutzerkontoService {

    /**
     * Ruft alle Professoren- und Studierendenkonten ab.
     *
     * @return Liste der benötigten Kontodaten
     */
    List<BenutzerkontoResponse> getBenutzerkonten();
}