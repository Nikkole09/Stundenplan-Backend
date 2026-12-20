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
}