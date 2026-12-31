package htw.projekt.stundenplan.backend.service;

import java.util.List;

import org.springframework.stereotype.Service;

import htw.projekt.stundenplan.backend.entity.Benutzerkonto;
import htw.projekt.stundenplan.backend.entity.Modul;
import htw.projekt.stundenplan.backend.repository.ModulRepository;
import htw.projekt.stundenplan.backend.util.Semesterzeitraum;

@Service
public class PlanungsgrundlageService {
    private final ModulRepository modulRepository;

    public PlanungsgrundlageService(ModulRepository modulRepository){
        this.modulRepository = modulRepository;
    }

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

    // Lädt alle Module der persönlichen Studienordnung.
    private List<Modul> ladeStudienordnungsmodule (Benutzerkonto benutzerin){
        return modulRepository
        .findByStudienordnungIdOrderBySemesterAscNummerAsc(
            benutzerin.getStudienordnung().getId()
        );
    }
}
