package htw.projekt.stundenplan.backend.service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import htw.projekt.stundenplan.backend.dto.dashboard.DashboardModule.Voraussetzung;
import htw.projekt.stundenplan.backend.dto.semesterplan.SemesterplanPlanungshinweis;
import htw.projekt.stundenplan.backend.entity.Angebotssemester;
import htw.projekt.stundenplan.backend.entity.Benutzerkonto;
import htw.projekt.stundenplan.backend.entity.Modul;
import htw.projekt.stundenplan.backend.service.AutomatischerPlanungsvorschlag.Abschlussprognose;
import htw.projekt.stundenplan.backend.service.AutomatischerPlanungsvorschlag.NichtEinplanbaresModul;
import htw.projekt.stundenplan.backend.service.BelegungsregelService.Planungsregeln;
import htw.projekt.stundenplan.backend.util.Semesterzeitraum;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AutomatischeSemesterplanungService {
    private static final int MAX_PLANUNGSSEMESTER = 120;            // Sicherheitsgrenze für die automatische Semesterplanung.

    private final PlanungsgrundlageService planungsgrundlageService;
    private final SemesterplanPruefungsService pruefungsService;
    private final SemesterplanVoraussetzungsService voraussetzungsService;

    public AutomatischeSemesterplanungService(PlanungsgrundlageService planungsgrundlageService,
        SemesterplanPruefungsService pruefungsService, SemesterplanVoraussetzungsService voraussetzungsService
    ){
        this.planungsgrundlageService = planungsgrundlageService;
        this.pruefungsService = pruefungsService;
        this.voraussetzungsService = voraussetzungsService;
    }

    // Erstellt einen individuellen Planungsvorschlag ohne Speicherung.
    @Transactional(readOnly = true)
    public AutomatischerPlanungsvorschlag erstelleVorschlag(
        Benutzerkonto benutzerin,
        Planungskonfiguration konfiguration
    ){
        if (konfiguration == null) {
            throw new IllegalArgumentException(
                "Die Planungskonfiguration fehlt."
            );
        }

        // Individuelle Planungsgrundlage aus T3 laden.
        Planungsgrundlage grundlage = planungsgrundlageService
        .ermittlePlanungsgrundlage(benutzerin);

        // Aktuelles Datum in Berlin bestimmen.
        LocalDate stichtag = LocalDate.now(ZoneId.of("Europe/Berlin"));

        return erstelleVorschlagAusGrundlage(
            grundlage,
            konfiguration,
            stichtag
        );
    }

    // Führt die einzelnen Schritte des Planungsalgorithmus zusammen.
    AutomatischerPlanungsvorschlag erstelleVorschlagAusGrundlage(
        Planungsgrundlage grundlage,
        Planungskonfiguration konfiguration,
        LocalDate stichtag
    ){

        int maximaleLp = konfiguration.maximaleLp();

        // Regeln der persönlichen Studienordnung einmalig laden.
        Planungsregeln regeln =
        voraussetzungsService.ladePlanungsregeln(
            grundlage.studienordnungId()
        );

        // Aktuelles persönliches Semester bestimmen.
        int planungsstart = Semesterzeitraum.aktuellesSemester(
            grundlage.studienbeginn(), stichtag
        );

        // Bearbeitbare Kopie des gespeicherten Plans erstellen.
        Map<Integer, List<Modul>> plan = kopierePlan(grundlage.gespeicherterPlan());

        // Bestandene Modul-IDs ermitteln.
        Set<Long> bestandeneModulIds = new HashSet<>();

        for (Modul modul : grundlage.bestandeneModule()) {
            bestandeneModulIds.add(modul.getId());
        }

        // Bereits bestehende LP-Überschreitungen erkennen.
        List<SemesterplanPlanungshinweis> planungshinweise =
        ermittleLpUeberschreitungen(plan, maximaleLp);

        // Noch offene Module in vergangenen Semestern erkennen.
        List<SemesterplanPlanungshinweis> vergangenheitsHinweise =
        ermittleVergangenheitsHinweise(
            plan,
            bestandeneModulIds,
            planungsstart
        );

        planungshinweise.addAll(vergangenheitsHinweise);

        // Neu hinzugefügte Module separat erfassen.
        Set<Long> neueModulIds = new HashSet<>();

        // Offene Module auf Semester verteilen.
        verteileOffeneModule(
            grundlage,
            plan,
            planungsstart,
            maximaleLp,
            neueModulIds,
            regeln
        );

        // Notwendige Lückensemester ergänzen.
        ergaenzeWartesemester(
            plan,
            planungsstart,
            neueModulIds
        );

        // Eingeplante LP je Semester berechnen.
        Map<Integer, Integer> lpJeSemester = berechneLpJeSemester(plan);

        // Nicht einplanbare Module erfassen.
        List<NichtEinplanbaresModul> nichtEinplanbareModule =
        ermittleNichtEinplanbareModule(
            grundlage,
            neueModulIds,
            maximaleLp,
            plan,
            planungsstart,
            regeln
        );

        // Den endgültigen Vorschlag mit denselben Regeln prüfen.
        Map<Long, List<Voraussetzung>> voraussetzungen = voraussetzungsService
        .ermittlePlanungsvoraussetzungenAusPlan(
            grundlage.studienbeginn(),
            grundlage.bestandeneModule(),
            plan,
            regeln
        );

        // Fehlende Voraussetzungen und Angebotsprobleme ausgeben.
        planungshinweise.addAll(
            pruefungsService.ermittlePlanungshinweiseAusPlan(
                grundlage.studienbeginn(),
                plan,
                voraussetzungen
            )
        );

        // Voraussichtliche Studiendauer berechnen.
        Abschlussprognose abschlussprognose =
        berechneAbschlussprognose(
            plan,
            bestandeneModulIds,
            nichtEinplanbareModule,
            planungshinweise
        );

        // Planungshinweise chronologisch sortieren.
        planungshinweise.sort(
            Comparator.comparing(
                SemesterplanPlanungshinweis::semesterNr
            )
        );

        // Fertigen Planungsvorschlag zurückgeben.
        return new AutomatischerPlanungsvorschlag(
            konfiguration,
            grundlage.studienordnung(),
            grundlage.studienbeginn(),
            planungsstart,
            plan,
            lpJeSemester,
            neueModulIds,
            planungshinweise,
            nichtEinplanbareModule,
            abschlussprognose
        );
    }

    // Erstellt eine bearbeitbare Kopie des gespeicherten Semesterplans.
    private Map<Integer, List<Modul>> kopierePlan(Map<Integer, List<Modul>> gespeicherterPlan) {
        Map<Integer, List<Modul>> plan = new TreeMap<>();

        gespeicherterPlan.forEach((semesterNr, semesterModule) -> plan.put(semesterNr,
                new ArrayList<>(semesterModule)
            )
        );

        return plan;
    }

    // Berechnet die gesamten eingeplanten LP eines Semesters.
    private int berechneSemesterLp(List<Modul> semesterModule) {
        return semesterModule.stream().mapToInt(Modul::getEcts).sum();
    }

    // Ermittelt die noch verfügbare LP-Kapazität.
    private int ermittleFreieLp(List<Modul> semesterModule,int maximaleLp){
        int eingeplanteLp = berechneSemesterLp(semesterModule);

        return Math.max(0, maximaleLp - eingeplanteLp);
    }

    // Berechnet die LP für sämtliche Semester des Vorschlags.
    private Map<Integer, Integer> berechneLpJeSemester(Map<Integer, List<Modul>> plan) {
        Map<Integer, Integer> lpJeSemester = new TreeMap<>();

        plan.forEach((semesterNr, semesterModule) ->
            lpJeSemester.put(
                semesterNr, berechneSemesterLp(semesterModule)
            )
        );

        return lpJeSemester;
    }

    // Ermittelt LP-Überschreitungen im bereits gespeicherten Plan.
    private List<SemesterplanPlanungshinweis> ermittleLpUeberschreitungen(Map<Integer, List<Modul>> plan, int maximaleLp) {
        List<SemesterplanPlanungshinweis> hinweise = new ArrayList<>();

        for (var semester : plan.entrySet()) {
            int eingeplanteLp = berechneSemesterLp(semester.getValue());
            if (eingeplanteLp > maximaleLp) {
                String begruendung = "Bereits " + eingeplanteLp
                + " LP eingeplant (max. "
                + maximaleLp + " LP). "
                + "Bestehende Module werden nicht automatisch entfernt.";

                hinweise.add(
                    new SemesterplanPlanungshinweis(
                        null,
                        semester.getKey(),
                        "LP_OBERGRENZE",
                        begruendung,
                        null,
                        null,
                        null
                    )
                );
            }
        }
        return hinweise;
    }

    // Verteilt geeignete offene Module auf ein persönliches Semester.
    private void planeSemester(
        String studienbeginn,
        int semesterNr,
        int maximaleLp,
        Map<Integer, List<Modul>> plan,
        List<Modul> offeneModule,
        Set<Long> neueModulIds,
        List<Modul> bestandeneModule,
        Planungsregeln regeln
    ) {
        List<Modul> semesterModule = plan.getOrDefault(
            semesterNr, new ArrayList<>()
        );

        // Berücksichtigt alle bereits eingeplanten Module.
        int freieLp = ermittleFreieLp(semesterModule, maximaleLp);

        // In vollen oder bereits überfüllten Semestern nichts ergänzen.
        if (freieLp == 0) {
            return;
        }

        String zeitraum = Semesterzeitraum.berechnen(
            studienbeginn, semesterNr
        );

        Iterator<Modul> iterator = offeneModule.iterator();

        while (iterator.hasNext() && freieLp > 0) {

            Modul modul = iterator.next();

            // Ist das Modul zu groß, wird das nächste Modul geprüft.
            if (modul.getEcts() > freieLp) {
                continue;
            }

            // Reguläres Angebotssemester ermitteln.
            Angebotssemester angebot = SemesterplanPruefungsService.ermittleAngebotssemester(modul);

            // Modul nur in einem geeigneten Semester einplanen.
            if (!SemesterplanPruefungsService.passtZumAngebotssemester(angebot, zeitraum)) {
                continue;
            }

            // NV und LP-Voraussetzungen müssen voraussichtlich erfüllt sein.
            List<Voraussetzung> voraussetzungen =
            voraussetzungsService.pruefeModulImSemester(
                modul,
                studienbeginn,
                semesterNr,
                bestandeneModule,
                plan,
                regeln
            );

            // Bei fehlenden notwendigen Voraussetzungen das Modul zurückstellen.
            if (!voraussetzungsService.ermittleFehlendeNotwendigeVoraussetzungen
                (voraussetzungen).isEmpty()
            ){
                continue;
            }

            // Modul in der passenden Reihenfolge hinzufügen.
            fuegeModulZumSemesterHinzu(modul, semesterModule);

            // Neue Zuordnung sofort für die nächste Prüfung bereitstellen.
            plan.put(semesterNr, semesterModule);

            neueModulIds.add(modul.getId());

            // Freie LP nach jeder Modulzuordnung aktualisieren.
            freieLp -= modul.getEcts();

            // Eingeplantes Modul aus der Liste offener Module entfernen.
            iterator.remove();
        }
    }

    // Fügt die Bachelorarbeit vor einem bereits geplanten Kolloquium ein.
    private void fuegeModulZumSemesterHinzu(
        Modul modul,
        List<Modul> semesterModule
    ){
        for (int i = 0; i < semesterModule.size(); i++) {
            if (voraussetzungsService.istPassendesAbschlusspaar(
                modul,semesterModule.get(i))
            ){
                semesterModule.add(i, modul);
                return;
            }
        }

        // Andere Module am Ende hinzufügen.
        semesterModule.add(modul);
    }

    // Verteilt offene Module chronologisch auf persönliche Semester.
    private void verteileOffeneModule(
        Planungsgrundlage grundlage,
        Map<Integer, List<Modul>> plan,
        int planungsstart,
        int maximaleLp,
        Set<Long> neueModulIds,
        Planungsregeln regeln
    ){
        // Module oberhalb der LP-Obergrenze können nicht eingeplant werden.
        List<Modul> offeneModule = new ArrayList<>(
            grundlage.offeneModule()
            .stream()
            .filter(modul -> modul.getEcts() <= maximaleLp)
            .toList()
        );

        // Module früherer regulärer Fachsemester bevorzugen.
        offeneModule.sort(
            Comparator.comparing(
                (Modul modul) -> voraussetzungsService.istAbschlusskolloquium(modul)
            )
            .thenComparing(Modul::getSemester)
            .thenComparing(Modul::getNummer)
            .thenComparing(Modul::getId)
        );

        // Spät eingeplante Voraussetzungen aus dem bisherigen Plan beachten.
        int letztesGespeichertesSemester = plan.entrySet()
        .stream()
        .filter(semester -> !semester.getValue().isEmpty())
        .mapToInt(Map.Entry::getKey)
        .max()
        .orElse(planungsstart - 1);

        long wartezeit = Math.max(
            0L,
            (long) letztesGespeichertesSemester - planungsstart + 1
        );

        int maximaleVersuche = (int) Math.min(
            MAX_PLANUNGSSEMESTER,
            wartezeit + 2L * (offeneModule.size() + 1)
        );

        int semesterOhneFortschritt = 0;

        // Semester chronologisch überprüfen.
        for (int versuch = 0;
            versuch < maximaleVersuche && !offeneModule.isEmpty();
            versuch++
        ) {
            int semesterNr = planungsstart + versuch;

            int vorher = offeneModule.size();

            planeSemester(
                grundlage.studienbeginn(),
                semesterNr,
                maximaleLp,
                plan,
                offeneModule,
                neueModulIds,
                grundlage.bestandeneModule(),
                regeln
            );

            // Erst nach dem letzten vorhandenen Semester abbrechen.
            if (semesterNr <= letztesGespeichertesSemester || offeneModule.size() < vorher) {
                semesterOhneFortschritt = 0;
            } else {
                semesterOhneFortschritt++;
            }

            // Beide Angebotssemester ohne Fortschritt geprüft.
            if (semesterOhneFortschritt >= 2) {
                break;
            }
        }
    }

    // Ergänzt fehlende Semester bis zum letzten neu belegten Semester.
    private void ergaenzeWartesemester(
        Map<Integer, List<Modul>> plan,
        int planungsstart,
        Set<Long> neueModulIds
    ){
        int letztesNeuBelegtesSemester = plan.entrySet().stream()
        .filter(semester ->
            semester.getValue()
            .stream()
            .anyMatch(modul ->
                neueModulIds.contains(
                    modul.getId()
                )
            )
        )
        .mapToInt(semester -> semester.getKey())
        .max()
        .orElse(planungsstart - 1);

        for (int semesterNr = planungsstart;
            semesterNr < letztesNeuBelegtesSemester;
            semesterNr++
        ){
            plan.computeIfAbsent(
                semesterNr, nr -> new ArrayList<>()
            );
        }
    }

    // Ermittelt Module, die nicht automatisch eingeplant werden konnten.
    private List<NichtEinplanbaresModul> ermittleNichtEinplanbareModule(
        Planungsgrundlage grundlage,
        Set<Long> neueModulIds,
        int maximaleLp,
        Map<Integer, List<Modul>> plan,
        int planungsstart,
        Planungsregeln regeln
    ){
        List<NichtEinplanbaresModul> nichtEinplanbareModule = new ArrayList<>();

        // Prüft fehlende Regeln am Ende des Planungszeitraums.
        int pruefsemester = planungsstart + MAX_PLANUNGSSEMESTER;

        Map<Integer, List<Modul>> planBisHorizont = new TreeMap<>(plan);

        planBisHorizont.keySet().removeIf(nr -> nr >= pruefsemester);

        for (Modul modul : grundlage.offeneModule()) {

            // Erfolgreich eingeplante Module überspringen.
            if (neueModulIds.contains(modul.getId())) {
                continue;
            }

            List<String> gruende = new ArrayList<>();

            // Modul überschreitet allein bereits die LP-Obergrenze.
            if (modul.getEcts() > maximaleLp) {

                gruende.add(
                    "Das Modul benötigt "
                    + modul.getEcts()
                    + " LP und überschreitet die LP-Obergrenze von "
                    + maximaleLp + " LP."
                );
            }

            // Voraussetzungen anhand aller bisherigen Planungen prüfen.
            List<Voraussetzung> voraussetzungen =
            voraussetzungsService.pruefeModulImSemester(
                modul,
                grundlage.studienbeginn(),
                pruefsemester,
                grundlage.bestandeneModule(),
                planBisHorizont,
                regeln
            );

            // Fehlende notwendige Voraussetzungen als Gründe übernehmen.
            for (Voraussetzung v : voraussetzungsService
                .ermittleFehlendeNotwendigeVoraussetzungen(voraussetzungen)
            ){

                gruende.add(
                    voraussetzungsService.erstelleHinweis(
                        modul.getId(),
                        pruefsemester,
                        v
                    ).begruendung()
                );
            }

            // Allgemeine Begründung, falls kein spezifischer Grund vorliegt.
            if (gruende.isEmpty()) {

                gruende.add(
                    "Innerhalb des Planungszeitraums war kein "
                    + "geeignetes Semester mit ausreichender "
                    + "LP-Kapazität verfügbar."
                );
            }

            nichtEinplanbareModule.add(
                new NichtEinplanbaresModul(
                    modul, gruende
                )
            );
        }
        return nichtEinplanbareModule;
    }

    // Erkennt noch nicht bestandene Module in vergangenen Semestern.
    private List<SemesterplanPlanungshinweis> ermittleVergangenheitsHinweise(
        Map<Integer, List<Modul>> plan,
        Set<Long> bestandeneModulIds,
        int planungsstart
    ){
        List<SemesterplanPlanungshinweis> hinweise = new ArrayList<>();

        for (var semester : plan.entrySet()) {

            // Nur vergangene Semester überprüfen.
            if (semester.getKey() >= planungsstart) {
                continue;
            }

            for (Modul modul : semester.getValue()) {

                // Bestandene Module benötigen keinen Hinweis.
                if (bestandeneModulIds.contains(modul.getId())) {
                    continue;
                }

                hinweise.add(
                    new SemesterplanPlanungshinweis(
                        modul.getId(),
                        semester.getKey(),
                        "VERGANGENES_SEMESTER",
                        "Das Modul ist in einem vergangenen "
                        + "Semester eingeplant und noch nicht bestanden. "
                        + "Bitte überprüfe die Semesterzuordnung.",
                        null,
                        null,
                        null
                    )
                );
            }
        }
        return hinweise;
    }

    // Berechnet die voraussichtliche Studiendauer des Vorschlags.
    private Abschlussprognose berechneAbschlussprognose(
        Map<Integer, List<Modul>> plan,
        Set<Long> bestandeneModulIds,
        List<NichtEinplanbaresModul> nichtEinplanbareModule,
        List<SemesterplanPlanungshinweis> planungshinweise
    ){

        // Ermittelt das letzte Semester mit eingeplanten Modulen.
        Integer letztesBelegtesSemester = plan.entrySet()
        .stream()
        .filter(semester -> !semester.getValue().isEmpty())
        .map(Map.Entry::getKey)
        .max(Integer::compareTo)
        .orElse(null);

        // Ermittelt das letzte Semester mit noch nicht bestandenen Modulen.
        Integer letztesOffenesSemester = plan.entrySet()
        .stream()
        .filter(semester -> semester.getValue()
            .stream()
            .anyMatch(modul ->
                !bestandeneModulIds.contains(
                    modul.getId()
                )
            )
        )
        .map(Map.Entry::getKey)
        .max(Integer::compareTo)
        .orElse(null);

        // Prüft, ob noch Module für den Studienabschluss fehlen.
        boolean bereitsAbgeschlossen = letztesOffenesSemester == null
        && nichtEinplanbareModule.isEmpty();

        Integer voraussichtlicheStudiendauer = null;

        // Notwendige Konflikte machen die Abschlussprognose unsicher.
        boolean hatBlockierendeHinweise = planungshinweise.stream()
        .anyMatch(h -> Set.of(
            "NV",
            "LP",
            "ANGEBOTSSEMESTER",
            "VERGANGENES_SEMESTER"
        ).contains(h.typ()));

        // Studiendauer nur bei vollständig möglicher Planung berechnen.
        if (!bereitsAbgeschlossen && nichtEinplanbareModule.isEmpty() && !hatBlockierendeHinweise) {
            voraussichtlicheStudiendauer = letztesOffenesSemester;
        }

        return new Abschlussprognose(
            voraussichtlicheStudiendauer,
            letztesBelegtesSemester,
            bereitsAbgeschlossen
        );
    }
}
