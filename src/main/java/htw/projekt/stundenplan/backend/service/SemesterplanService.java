package htw.projekt.stundenplan.backend.service;

import htw.projekt.stundenplan.backend.entity.Benutzerkonto;
import htw.projekt.stundenplan.backend.entity.Modul;
import htw.projekt.stundenplan.backend.enums.FortschrittStatus;
import htw.projekt.stundenplan.backend.repository.ModulRepository;
import htw.projekt.stundenplan.backend.repository.FortschrittRepository;
import htw.projekt.stundenplan.backend.repository.SemesterplanEintragRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SemesterplanService {

    private final ModulRepository modulRepository;
    private final FortschrittRepository fortschrittRepository;
    private final SemesterplanEintragRepository semesterplanRepository;

    public SemesterplanService(
            ModulRepository modulRepository,
            FortschrittRepository fortschrittRepository,
            SemesterplanEintragRepository semesterplanRepository) {

        this.modulRepository = modulRepository;
        this.fortschrittRepository = fortschrittRepository;
        this.semesterplanRepository = semesterplanRepository;
    }

    // Ermittelt die verfügbaren Module der angemeldeten Studentin.
    @Transactional(readOnly = true)
    public List<Modul> ermittleVerfuegbareModule(Benutzerkonto benutzerin) {
        // Prüft, ob eine Studienordnung vorhanden ist.
if (benutzerin.getStudienordnung() == null) {
    throw new IllegalArgumentException(
            "Der Studentin ist keine Studienordnung zugeordnet."
    );
}

        Long benutzerId = benutzerin.getId();
        Long studienordnungId = benutzerin.getStudienordnung().getId();

        // Lädt alle Module der eigenen Studienordnung.
        List<Modul> module = modulRepository
                .findByStudienordnungIdOrderBySemesterAscNummerAsc(
                        studienordnungId
                );

        // Ermittelt die IDs aller bereits bestandenen Module.
        List<Long> bestandeneModulIds = fortschrittRepository
                .findAllForUser(benutzerId)
                .stream()
                .filter(f -> f.getStatus() == FortschrittStatus.BESTANDEN)
                .map(f -> f.getModul().getId())
                .toList();

        // Ermittelt die IDs aller bereits eingeplanten Module.
        List<Long> geplanteModulIds = semesterplanRepository
                .findPlannedModuleIds(benutzerId);

        // Entfernt bestandene und bereits eingeplante Module.
        return module.stream()
                .filter(m -> !bestandeneModulIds.contains(m.getId()))
                .filter(m -> !geplanteModulIds.contains(m.getId()))
                .toList();
    }

    // Prüft, ob ein Modul zum persönlichen Semesterplan hinzugefügt werden darf.
@Transactional(readOnly = true)
public Modul pruefeModulzuordnung(Benutzerkonto benutzerin, Long modulId) {

    // Prüft, ob der Studentin eine Studienordnung zugeordnet wurde.
    if (benutzerin.getStudienordnung() == null) {
        throw new IllegalArgumentException(
                "Der Studentin ist keine Studienordnung zugeordnet."
        );
    }

    // Prüft, ob eine Modul-ID übergeben wurde.
    if (modulId == null) {
        throw new IllegalArgumentException(
                "Es wurde keine Modul-ID angegeben."
        );
    }

    // Prüft, ob das gewünschte Modul existiert.
    Modul modul = modulRepository.findById(modulId)
            .orElseThrow(() -> new IllegalArgumentException(
                    "Das Modul wurde nicht gefunden."
            ));

    // Prüft, ob das Modul zur eigenen Studienordnung gehört.
    if (!modul.getStudienordnung().getId()
            .equals(benutzerin.getStudienordnung().getId())) {

        throw new IllegalArgumentException(
                "Das Modul gehört nicht zur eigenen Studienordnung."
        );
    }

    // Prüft, ob das Modul bereits eingeplant wurde.
    if (semesterplanRepository.existsByBenutzer_IdAndModul_Id(
            benutzerin.getId(), modulId)) {

        throw new IllegalArgumentException(
                "Das Modul wurde bereits eingeplant."
        );
    }

    // Prüft, ob das Modul bereits bestanden wurde.
    boolean bestanden = fortschrittRepository
            .findAllForUser(benutzerin.getId())
            .stream()
            .anyMatch(f -> f.getModul().getId().equals(modulId)
                    && f.getStatus() == FortschrittStatus.BESTANDEN);

    if (bestanden) {
        throw new IllegalArgumentException(
                "Das Modul wurde bereits bestanden."
        );
    }

    return modul;
}
}