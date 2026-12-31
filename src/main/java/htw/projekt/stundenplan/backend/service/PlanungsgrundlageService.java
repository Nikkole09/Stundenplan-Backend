package htw.projekt.stundenplan.backend.service;

import org.springframework.stereotype.Service;

import htw.projekt.stundenplan.backend.entity.Benutzerkonto;
import htw.projekt.stundenplan.backend.util.Semesterzeitraum;

@Service
public class PlanungsgrundlageService {

    // Prüft die persönlichen Angaben für die Semesterplanung.
    private void pruefeStudiendaten(Benutzerkonto benutzerin) {

        if (benutzerin == null || benutzerin.getId() == null) {
            throw new IllegalArgumentException(
                "Kein gültiges Benutzerkonto vorhanden."
            );
        }

        if (benutzerin.getStudienordnung() == null || benutzerin.getStudienordnung().getId() == null)
        {
            throw new IllegalArgumentException("Der Studentin ist keine Studienordnung zugeordnet.");
        }

        // Verwendet die bestehende Prüfung des Studienbeginns.
        Semesterzeitraum.berechnen(benutzerin.getStudienjahrgang(),1);
    }
}
