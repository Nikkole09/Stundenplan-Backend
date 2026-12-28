package htw.projekt.stundenplan.backend.service;

import htw.projekt.stundenplan.backend.entity.Benutzerkonto;
import htw.projekt.stundenplan.backend.entity.Modul;
import htw.projekt.stundenplan.backend.entity.SemesterplanEintrag;
import htw.projekt.stundenplan.backend.enums.FortschrittStatus;
import htw.projekt.stundenplan.backend.repository.ModulRepository;
import htw.projekt.stundenplan.backend.repository.FortschrittRepository;
import htw.projekt.stundenplan.backend.repository.SemesterplanEintragRepository;
import htw.projekt.stundenplan.backend.repository.SemesterplanSemesterRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import htw.projekt.stundenplan.backend.dto.dashboard.DashboardModule;
import htw.projekt.stundenplan.backend.dto.dashboard.DashboardUser;
import htw.projekt.stundenplan.backend.dto.semesterplan.SemesterplanResponse;
import htw.projekt.stundenplan.backend.dto.semesterplan.SemesterplanSemesterResponse;
import htw.projekt.stundenplan.backend.dto.semesterplan.SemesterplanSaveRequest;
import htw.projekt.stundenplan.backend.entity.SemesterplanSemester;
import htw.projekt.stundenplan.backend.util.Semesterzeitraum;


import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.HashMap;
import java.util.HashSet;

@Service
public class SemesterplanService {

    private final ModulRepository modulRepository;
    private final FortschrittRepository fortschrittRepository;
    private final SemesterplanEintragRepository semesterplanRepository;
    private final DashboardService dashboardService;
    private final SemesterplanSemesterRepository semesterRepository;

    public SemesterplanService(
        ModulRepository modulRepository,
        FortschrittRepository fortschrittRepository,
        SemesterplanEintragRepository semesterplanRepository,
        DashboardService dashboardService,
        SemesterplanSemesterRepository semesterRepository) {

        this.modulRepository = modulRepository;
        this.fortschrittRepository = fortschrittRepository;
        this.semesterplanRepository = semesterplanRepository;
        this.dashboardService = dashboardService;
        this.semesterRepository = semesterRepository;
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
            benutzerin.getProfilbild() == null ? null : "/api/profil/bild" // Wenn kein Profilbild da ist, zeigt der Header die Initialen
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

// Speichert den vollständigen persönlichen Semesterplan.
@Transactional
public void speichereSemesterplan(
        Benutzerkonto benutzerin,
        SemesterplanSaveRequest request) {

if (benutzerin.getStudienordnung() == null) {
        throw new IllegalArgumentException(
                "Der Studentin ist keine Studienordnung zugeordnet."
        );
}

if (request == null || request.semester() == null) {
        throw new IllegalArgumentException(
                "Es wurde kein Semesterplan übermittelt."
        );
}

Long benutzerId = benutzerin.getId();

    // Lädt die bisher gespeicherten Modulzuordnungen.
Map<Long, SemesterplanEintrag> bisherigeEintraege =
        semesterplanRepository.findAllForUser(benutzerId)
                .stream()
                .collect(Collectors.toMap(
                        eintrag -> eintrag.getModul().getId(),
                        Function.identity()
                ));

    // Speichert die gewünschten Semester und Modulzuordnungen.
Set<Integer> semesterNummern = new HashSet<>();
Map<Long, Integer> gewuenschteModule = new HashMap<>();
Map<Long, Modul> neueModule = new HashMap<>();
Map<Long, Integer> gewuenschtePositionen = new HashMap<>();

    // Überprüft zunächst den gesamten übermittelten Semesterplan.
for (var semester : request.semester()) {

        if (semester == null || semester.semesterNr() == null
                || semester.semesterNr() < 1) {
        throw new IllegalArgumentException(
                "Ungültige Semesterzahl."
        );
        }

        if (!semesterNummern.add(semester.semesterNr())) {
        throw new IllegalArgumentException(
                "Ein Semester wurde mehrfach angegeben."
        );
        }

        if (semester.modulIds() == null) {
        throw new IllegalArgumentException(
                "Die Modulliste darf nicht fehlen."
        );
        }

        for (int position = 0;
        position < semester.modulIds().size();
        position++) {
                Long modulId = semester.modulIds().get(position);

        if (modulId == null || modulId < 1) {
                throw new IllegalArgumentException(
                        "Ungültige Modul-ID."
                );
        }

            // Verhindert doppelte Module im gesamten Semesterplan.
        if (gewuenschteModule.containsKey(modulId)) {
                throw new IllegalArgumentException(
                        "Ein Modul wurde mehrfach eingeplant."
                );
        }

        if (bisherigeEintraege.containsKey(modulId)) {

                // Bereits eingeplante Module dürfen erhalten bleiben.
                Modul modul = bisherigeEintraege.get(modulId).getModul();

                if (!modul.getStudienordnung().getId()
                        .equals(benutzerin.getStudienordnung().getId())) {
                throw new IllegalArgumentException(
                        "Das Modul gehört nicht zur eigenen Studienordnung."
                );
                }

        } else {

                // Neue Modulzuordnungen mit der Logik aus T5 prüfen.
                Modul modul = pruefeModulzuordnung(benutzerin, modulId);
                neueModule.put(modulId, modul);
        }

                gewuenschteModule.put(modulId, semester.semesterNr());
                gewuenschtePositionen.put(modulId, position);
        }
}

    // Lädt die bisher gespeicherten persönlichen Semester.
List<SemesterplanSemester> bisherigeSemester = semesterRepository
        .findByBenutzer_IdOrderBySemesterNrAsc(benutzerId);

Set<Integer> gespeicherteSemesterNummern = bisherigeSemester
        .stream()
        .map(SemesterplanSemester::getSemesterNr)
        .collect(Collectors.toSet());

    // Speichert neue Semester, auch wenn sie keine Module enthalten.
for (Integer semesterNr : semesterNummern) {

        if (!gespeicherteSemesterNummern.contains(semesterNr)) {
        semesterRepository.save(
                new SemesterplanSemester(benutzerin, semesterNr)
        );
        }
}

    // Entfernt nicht mehr eingeplante Module.
for (SemesterplanEintrag eintrag : bisherigeEintraege.values()) {

        if (!gewuenschteModule.containsKey(eintrag.getModul().getId())) {
        semesterplanRepository.delete(eintrag);
        }
}

    // Speichert neue Modulzuordnungen oder aktualisiert bestehende.
for (Map.Entry<Long, Integer> zuordnung : gewuenschteModule.entrySet()) {

        Long modulId = zuordnung.getKey();
        Integer semesterNr = zuordnung.getValue();
        Integer position = gewuenschtePositionen.get(modulId);

        if (bisherigeEintraege.containsKey(modulId)) {

        SemesterplanEintrag eintrag = bisherigeEintraege.get(modulId);

        if (!eintrag.getSemesterNr().equals(semesterNr)|| !position.equals(eintrag.getPosition())) {
                eintrag.setSemesterNr(semesterNr);
                eintrag.setPosition(position);
                semesterplanRepository.save(eintrag);
        }

        } else {

        semesterplanRepository.save(
                new SemesterplanEintrag(
                        benutzerin,
                        neueModule.get(modulId),
                        semesterNr,
                        position
                )
        );
        }
}

    // Entfernt Semester, die nicht mehr zum persönlichen Plan gehören.
for (SemesterplanSemester semester : bisherigeSemester) {

        if (!semesterNummern.contains(semester.getSemesterNr())) {
        semesterRepository.delete(semester);
        }
}
}
}