package htw.projekt.stundenplan.backend.service;

import java.util.List;

import org.springframework.stereotype.Service;

import htw.projekt.stundenplan.backend.entity.Benutzerkonto;
import htw.projekt.stundenplan.backend.entity.Fortschritt;
import htw.projekt.stundenplan.backend.entity.Modul;
import htw.projekt.stundenplan.backend.repository.FortschrittRepository;
import htw.projekt.stundenplan.backend.repository.ModulRepository;
import htw.projekt.stundenplan.backend.util.Semesterzeitraum;

@Service
public class PlanungsgrundlageService {
    private final ModulRepository modulRepository;
    private final FortschrittRepository fortschrittRepository;
    private final BelegungsregelService belegungsregelService;

    public PlanungsgrundlageService(ModulRepository modulRepository,
        FortschrittRepository fortschrittRepository, BelegungsregelService belegungsregelService
    ){
        this.modulRepository = modulRepository;
        this.fortschrittRepository = fortschrittRepository;
        this.belegungsregelService = belegungsregelService;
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

    // Lädt die tatsächlichen Studienleistungen der eigenen StuPO.
    private List<Fortschritt> ladeStudienleistungen(Benutzerkonto benutzerin){
        Long studienordnungId = benutzerin.getStudienordnung().getId();

        return fortschrittRepository.findAllForUser(benutzerin.getId())
        .stream()
        .filter(fortschritt -> studienordnungId.equals(
            fortschritt.getModul().getStudienordnung().getId()
        )).toList();
    }

    // Ermittelt tatsächlich bestandene Module ohne Doppelzählung.
    private List<Modul> ermittleBestandeneModule(Benutzerkonto benutzerin, List<Fortschritt> studienleistungen) {
        return belegungsregelService.ermittleBestandeneModule(
            benutzerin,
            studienleistungen
        );
    }
}
