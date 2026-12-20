package htw.projekt.stundenplan.backend.service;

import htw.projekt.stundenplan.backend.entity.Benutzerkonto;
import htw.projekt.stundenplan.backend.entity.Modul;
import htw.projekt.stundenplan.backend.entity.SemesterplanEintrag;
import htw.projekt.stundenplan.backend.enums.FortschrittStatus;
import htw.projekt.stundenplan.backend.repository.ModulRepository;
import htw.projekt.stundenplan.backend.repository.FortschrittRepository;
import htw.projekt.stundenplan.backend.repository.SemesterplanEintragRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import htw.projekt.stundenplan.backend.dto.dashboard.DashboardModule;
import htw.projekt.stundenplan.backend.dto.dashboard.DashboardUser;
import htw.projekt.stundenplan.backend.dto.semesterplan.SemesterplanResponse;
import htw.projekt.stundenplan.backend.dto.semesterplan.SemesterplanSemesterResponse;
import htw.projekt.stundenplan.backend.entity.SemesterplanEintrag;
import htw.projekt.stundenplan.backend.util.Semesterzeitraum;


import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class SemesterplanService {

    private final ModulRepository modulRepository;
    private final FortschrittRepository fortschrittRepository;
    private final SemesterplanEintragRepository semesterplanRepository;
    private final DashboardService dashboardService;

    public SemesterplanService(
        ModulRepository modulRepository,
        FortschrittRepository fortschrittRepository,
        SemesterplanEintragRepository semesterplanRepository,
        DashboardService dashboardService) {

        this.modulRepository = modulRepository;
        this.fortschrittRepository = fortschrittRepository;
        this.semesterplanRepository = semesterplanRepository;
        this.dashboardService = dashboardService;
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

// Lädt den vollständigen persönlichen Semesterplan.
@Transactional(readOnly = true)
public SemesterplanResponse ladeSemesterplan(Benutzerkonto benutzerin) {

if (benutzerin.getStudienordnung() == null) {
        throw new IllegalArgumentException(
                "Der Studentin ist keine Studienordnung zugeordnet."
        );
}

Long benutzerId = benutzerin.getId();

    // Erstellt die persönlichen Profildaten.
    DashboardUser user = new DashboardUser(
            benutzerId,
            benutzerin.getName(),
            benutzerin.getEmail(),
            null
    );

    // Lädt alle eingeplanten Semester einschließlich leerer Semester.
    List<Integer> semesterNummern = semesterplanRepository
        .findPlannedSemesterNumbers(benutzerId);

    // Lädt die gespeicherten Modulzuordnungen.
    List<SemesterplanEintrag> eintraege = semesterplanRepository
        .findAllForUser(benutzerId);

    // Lädt die Module mit ihrem tatsächlichen Status und ihren Noten.
    Map<Long, DashboardModule> moduleNachId = dashboardService
        .loadSemesterplanModules(benutzerin)
        .stream()
        .collect(Collectors.toMap(
                DashboardModule::id,
                Function.identity()
        ));

    String studienbeginn = benutzerin.getStudienjahrgang();

if (studienbeginn == null) {
        studienbeginn = "";
}

    List<SemesterplanSemesterResponse> semester = new ArrayList<>();

    // Erstellt jedes persönliche Semester mit seinen Modulen.
    for (Integer semesterNr : semesterNummern) {

        List<DashboardModule> semesterModule = new ArrayList<>();

        for (SemesterplanEintrag eintrag : eintraege) {

            if (eintrag.getSemesterNr().equals(semesterNr)) {

                DashboardModule modul = moduleNachId.get(
                        eintrag.getModul().getId()
                );

                if (modul != null) {
                    semesterModule.add(modul);
                }
            }
        }

        semester.add(new SemesterplanSemesterResponse(
                semesterNr,
                ermittleZeitraum(studienbeginn, semesterNr),
                semesterModule
        ));
    }

    // Gibt alle Daten des persönlichen Semesterplans zurück.
    return new SemesterplanResponse(
            user,
            benutzerin.getStudienordnung().getKennung(),
            studienbeginn,
            benutzerin.getStudienordnung().getGesamtEcts(),
            semester
    );
}

// Berechnet den Semesterzeitraum anhand des Studienbeginns.
private String ermittleZeitraum(String studienbeginn, Integer semesterNr) {
    try {
        return Semesterzeitraum.berechnen(studienbeginn, semesterNr);
    } catch (IllegalArgumentException e) {
        return "";
    }
}
// Liefert die verfügbaren Module mit ihren Informationen für das Frontend.
@Transactional(readOnly = true)
public List<DashboardModule> ladeVerfuegbareModule(Benutzerkonto benutzerin) {

    // Ermittelt die IDs der Module, die noch hinzugefügt werden dürfen.
    Set<Long> verfuegbareModulIds = ermittleVerfuegbareModule(benutzerin)
        .stream()
        .map(Modul::getId)
        .collect(Collectors.toSet());

    // Lädt die Modulinformationen und filtert nach den verfügbaren IDs.
    return dashboardService.loadSemesterplanModules(benutzerin)
        .stream()
        .filter(modul -> verfuegbareModulIds.contains(modul.id()))
        .toList();
}
}