package htw.projekt.stundenplan.backend.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import htw.projekt.stundenplan.backend.dto.BenutzerkontoResponse;
import htw.projekt.stundenplan.backend.enums.Rolle;
import htw.projekt.stundenplan.backend.repository.BenutzerkontoRepository;

/**
 * Funktion:
 * Ruft bestehende Professoren- und Studierendenkonten
 * für die Kontenübersicht im Admin-Bereich ab.
 *
 * @author Nicole Eisner
 */
@Service
public class BenutzerkontoServiceImpl implements BenutzerkontoService {

    private final BenutzerkontoRepository benutzerkontoRepository;

    // Repository für den Zugriff auf die Datenbank einbinden
    public BenutzerkontoServiceImpl(
            BenutzerkontoRepository benutzerkontoRepository) {
        this.benutzerkontoRepository = benutzerkontoRepository;
    }

    /**
     * Lädt alle Professoren- und Studierendenkonten
     * mit den benötigten Daten für die Kontenübersicht.
     *
     * @return Liste der Benutzerkonten
     */
    @Override
    @Transactional(readOnly = true)
    public List<BenutzerkontoResponse> getBenutzerkonten() {

        // Festlegen, welche Benutzerrollen abgerufen werden sollen
        List<Rolle> rollen = List.of(
                Rolle.ROLE_PROF,
                Rolle.ROLE_STUDENT
        );

        // Konten mit den ausgewählten Rollen aus der Datenbank laden
        return benutzerkontoRepository.findKontenByRollen(rollen);
    }
}