package htw.projekt.stundenplan.backend.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import htw.projekt.stundenplan.backend.entity.Benutzerkonto;
import htw.projekt.stundenplan.backend.entity.Fortschritt;
import htw.projekt.stundenplan.backend.entity.Modul;
import htw.projekt.stundenplan.backend.entity.SemesterplanEintrag;
import htw.projekt.stundenplan.backend.repository.FortschrittRepository;
import htw.projekt.stundenplan.backend.repository.ModulRepository;
import htw.projekt.stundenplan.backend.repository.SemesterplanEintragRepository;
import htw.projekt.stundenplan.backend.util.Semesterzeitraum;

@Service
public class PlanungsgrundlageService {
    private final ModulRepository modulRepository;
    private final FortschrittRepository fortschrittRepository;
    private final BelegungsregelService belegungsregelService;
    private final SemesterplanEintragRepository semesterplanRepository;

    public PlanungsgrundlageService(ModulRepository modulRepository,
        FortschrittRepository fortschrittRepository, BelegungsregelService belegungsregelService,
        SemesterplanEintragRepository semesterplanRepository
    ){
        this.modulRepository = modulRepository;
        this.fortschrittRepository = fortschrittRepository;
        this.belegungsregelService = belegungsregelService;
        this.semesterplanRepository = semesterplanRepository;
    }

    // Erstellt die individuelle Ausgangsgrundlage für den Planungsalgorithmus.
    @Transactional(readOnly = true)
    public Planungsgrundlage ermittlePlanungsgrundlage(
        Benutzerkonto benutzerin
    ){
        // Persönliche Studiendaten prüfen.
        pruefeStudiendaten(benutzerin);

        // Module der eigenen Studienordnung laden.
        List<Modul> module = ladeStudienordnungsmodule(benutzerin);

        // Tatsächliche Studienleistungen laden.
        List<Fortschritt> studienleistungen = ladeStudienleistungen(benutzerin);

        // Bestandene Module ermitteln.
        List<Modul> bestandeneModule = ermittleBestandeneModule(benutzerin, studienleistungen);

        // Bereits gespeicherten Semesterplan laden.
        Map<Integer, List<Modul>> gespeicherterPlan = ladeGespeichertenPlan(benutzerin, module);

        // Noch einzuplanende Module ermitteln.
        List<Modul> offeneModule = ermittleOffeneModule(module, bestandeneModule, gespeicherterPlan);

        // Alle benötigten Informationen zusammenführen.
        return new Planungsgrundlage(
            benutzerin.getStudienordnung().getId(),
            benutzerin.getStudienordnung().getKennung(),
            benutzerin.getStudienjahrgang(),
            benutzerin.getStudienordnung().getStandardsemester(),
            benutzerin.getStudienordnung().getGesamtEcts(),

            module,
            studienleistungen,
            bestandeneModule,
            gespeicherterPlan,
            offeneModule
        );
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

    // Lädt den gespeicherten Semesterplan mit allen Modulzuordnungen.
    private Map<Integer, List<Modul>> ladeGespeichertenPlan(Benutzerkonto benutzerin, List<Modul> studienordnungsmodule) {
        Long benutzerId = benutzerin.getId();

        Map<Integer, List<Modul>> plan = new TreeMap<>();

        // Lädt alle vorhandenen Semester einschließlich leerer Semester.
        for (Integer semesterNr :
            semesterplanRepository.findPlannedSemesterNumbers(benutzerId)
        ){

            plan.put(semesterNr, new ArrayList<>());
        }

        // Ermittelt alle gültigen Modul-IDs der eigenen Studienordnung.
        Set<Long> gueltigeModulIds = new HashSet<>();

        for (Modul modul : studienordnungsmodule) {
            gueltigeModulIds.add(modul.getId());
        }

        // Speichert bereits berücksichtigte Modul-IDs.
        Set<Long> eingeplanteModulIds = new HashSet<>();

        List<SemesterplanEintrag> eintraege = semesterplanRepository.findAllForUser(benutzerId);

        for (SemesterplanEintrag eintrag : eintraege) {
            Modul modul = eintrag.getModul();

            // Verhindert Module einer anderen Studienordnung.
            if (!gueltigeModulIds.contains(modul.getId())) {
                throw new IllegalArgumentException(
                    "Der Semesterplan enthält ein Modul "
                    + "aus einer anderen Studienordnung."
                );
            }

            // Verhindert doppelte Modulzuordnungen.
            if (!eingeplanteModulIds.add(modul.getId())) {
                throw new IllegalArgumentException(
                    "Das Modul " + modul.getNummer()
                    + " ist bereits mehrfach eingeplant."
                );
            }

            plan.computeIfAbsent(
                eintrag.getSemesterNr(),
                semesterNr -> new ArrayList<>()
            ).add(modul);
        }
        return plan;
    }

    // Ermittelt alle noch nicht bestandenen und nicht eingeplanten Module.
    private List<Modul> ermittleOffeneModule(List<Modul> studienordnungsmodule, List<Modul> bestandeneModule,
        Map<Integer, List<Modul>> gespeicherterPlan
    ){
        Set<Long> beruecksichtigteModulIds = new HashSet<>();

        // Bestandene Module von der Neuplanung ausschließen.
        for (Modul modul : bestandeneModule) {
            beruecksichtigteModulIds.add(modul.getId());
        }

        // Bereits eingeplante Module von der Neuplanung ausschließen.
        for (List<Modul> semesterModule : gespeicherterPlan.values()) {
            for (Modul modul : semesterModule) {
                beruecksichtigteModulIds.add(modul.getId());
            }
        }

        List<Modul> offeneModule = new ArrayList<>();

        for (Modul modul : studienordnungsmodule) {
            // Separate Wahlpflicht-Katalogeinträge nicht zusätzlich zu den regulären Wahlpflicht-Slots einplanen.
            if (modul.getNummer().matches("(?i)WP\\d+")) {
                continue;
            }

            // add() liefert false, wenn die Modul-ID bereits existiert.
            if (beruecksichtigteModulIds.add(modul.getId())) {
                offeneModule.add(modul);
            }
        }
        return offeneModule;
    }
}
