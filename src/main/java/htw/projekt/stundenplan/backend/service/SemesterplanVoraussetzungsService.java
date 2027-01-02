package htw.projekt.stundenplan.backend.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import htw.projekt.stundenplan.backend.dto.dashboard.DashboardModule.Voraussetzung;
import htw.projekt.stundenplan.backend.dto.semesterplan.SemesterplanSaveRequest;
import htw.projekt.stundenplan.backend.dto.semesterplan.SemesterplanVoraussetzungshinweis;
import htw.projekt.stundenplan.backend.entity.Angebotssemester;
import htw.projekt.stundenplan.backend.entity.Benutzerkonto;
import htw.projekt.stundenplan.backend.entity.Modul;
import htw.projekt.stundenplan.backend.repository.FortschrittRepository;
import htw.projekt.stundenplan.backend.repository.ModulRepository;
import htw.projekt.stundenplan.backend.service.BelegungsregelService.Planungsregeln;
import htw.projekt.stundenplan.backend.util.Semesterzeitraum;

import org.springframework.transaction.annotation.Transactional;

@Service
public class SemesterplanVoraussetzungsService {
    private final ModulRepository modulRepository;
    private final FortschrittRepository fortschrittRepository;
    private final BelegungsregelService belegungsregelService;

    public SemesterplanVoraussetzungsService(ModulRepository modulRepository,
        FortschrittRepository fortschrittRepository, BelegungsregelService belegungsregelService
    ){
        this.modulRepository = modulRepository;
        this.fortschrittRepository = fortschrittRepository;
        this.belegungsregelService = belegungsregelService;
    }

    // Bereitet die übermittelten Semester und Modulzuordnungen auf.
    Map<Integer, List<Modul>> ladeGeplanteModule(
        Benutzerkonto user,
        SemesterplanSaveRequest request
    ){
        if(user.getStudienordnung() == null){
            throw new IllegalArgumentException(
                "Der Studentin ist keine Studienordnung zugeordnet."
            );
        }


        if(request == null || request.semester() == null){
            throw new IllegalArgumentException(
                "Es wurde kein Semesterplan übermittelt."
            );
        }

        // Lädt ausschließlich Module der eigenen Studienordnung.
        Map<Long, Modul> moduleNachId = modulRepository
        .findByStudienordnungId(
            user.getStudienordnung().getId()
        )
        .stream()
        .collect(Collectors.toMap(
            Modul::getId, Function.identity()
        ));

        // Sortiert persönliche Semester nach ihrer Semesterzahl.
        Map<Integer, List<Modul>> plan = new TreeMap<>();

        Set<Long> eingeplanteModulIds = new HashSet<>();

        for(var semester : request.semester()){
            if(semester == null || semester.semesterNr() == null || semester.semesterNr() < 1) {
                throw new IllegalArgumentException(
                    "Ungültige Semesterzahl."
                );
            }

            if(plan.containsKey(semester.semesterNr())){
                throw new IllegalArgumentException(
                    "Ein Semester wurde mehrfach angegeben."
                );
            }

            if (semester.modulIds() == null) {
                throw new IllegalArgumentException(
                    "Die Modulliste darf nicht fehlen."
                );
            }

            List<Modul> semesterModule = new ArrayList<>();

            for (Long modulId : semester.modulIds()) {
                if(modulId == null || modulId <1){
                    throw new IllegalArgumentException("Ungültige Modul-ID.");
                }

                Modul modul = moduleNachId.get(modulId);

                if(modul == null){
                    throw new IllegalArgumentException(
                        "Das Modul gehört nicht zur eigenen Studienordnung "
                        + "oder wurde nicht gefunden."
                    );
                }

                if(!eingeplanteModulIds.add(modulId)){
                    throw new IllegalArgumentException(
                        "Ein Modul wurde mehrfach eingeplant."
                    );
                }

                semesterModule.add(modul);
            }

            plan.put(semester.semesterNr(), semesterModule);
        }
        return plan;
    }

    // Prüft Voraussetzungen anhand tatsächlicher und früher geplanter Module.
    @Transactional(readOnly = true)
    public Map<Long, List<Voraussetzung>> ermittlePlanungsvoraussetzungen(
        Benutzerkonto user, SemesterplanSaveRequest request
    ){
        return ermittlePlanungsvoraussetzungenAusPlan(user, ladeGeplanteModule(user, request));
    }

    // Ermittelt tatsächliche und früher eingeplante Module ohne Doppelzählung.
    List<Modul> ermittleVoraussichtlichBestandeneModule(
        List<Modul> bestandeneModule,
        Map<Integer, List<Modul>> plan,
        int semesterNr
    ){
        Map<Long, Modul> voraussichtlichBestanden = new LinkedHashMap<>();

        // Tatsächlich bestandene Module berücksichtigen.
        for (Modul modul : bestandeneModule) {
            voraussichtlichBestanden.put(
                modul.getId(), modul
            );
        }

        // Ausschließlich früher eingeplante Module berücksichtigen.
        for (var semester : plan.entrySet()) {

            if (semester.getKey() >= semesterNr) {
                continue;
            }

            for (Modul modul : semester.getValue()) {
                voraussichtlichBestanden.putIfAbsent(
                    modul.getId(), modul
                );
            }
        }

        return List.copyOf(
            voraussichtlichBestanden.values()
        );
    }

    // Lädt die Regeln für eine vollständige Planung nur einmal.
    Planungsregeln ladePlanungsregeln(Long studienordnungId) {
        return belegungsregelService.ladePlanungsregeln(studienordnungId);
    }

    // Erkennt die Abschlusskolloquien beider Studienordnungen.
    boolean istAbschlusskolloquium(Modul modul) {
        String stupo = modul.getStudienordnung().getKennung();

        return ("08/24".equals(stupo) && "B65".equals(modul.getNummer()))
        || ("17/14".equals(stupo) && "B63".equals(modul.getNummer()));
    }

    // Erkennt das zur jeweiligen Studienordnung gehörende Abschlusspaar.
    boolean istPassendesAbschlusspaar(
        Modul arbeit,
        Modul kolloquium
    ) {
        if (!istAbschlusskolloquium(kolloquium) || !kolloquium.getStudienordnung().getId()
            .equals(arbeit.getStudienordnung().getId())
        ){
            return false;
        }

        String stupo = kolloquium.getStudienordnung().getKennung();

        return ("08/24".equals(stupo) && "B66".equals(arbeit.getNummer()))
        || ("17/14".equals(stupo) && "B64".equals(arbeit.getNummer()));
    }

    // Berücksichtigt eine zulässige Bachelorarbeit im selben Semester.
    private List<Modul> ergaenzeBachelorarbeitImSelbenSemester(
        Modul modul,
        String studienbeginn,
        int semesterNr,
        List<Modul> voraussichtlichBestanden,
        Map<Integer, List<Modul>> plan,
        Planungsregeln regeln
    ) {
        // Sonderregel gilt ausschließlich für Abschlusskolloquien.
        if (!istAbschlusskolloquium(modul)) {
            return voraussichtlichBestanden;
        }

        for (Modul arbeit : plan.getOrDefault(semesterNr, List.of())) {

            // Nur das passende Abschlusspaar berücksichtigen.
            if (!istPassendesAbschlusspaar(arbeit, modul)) {
                continue;
            }

            // Bereits bestandene Bachelorarbeit nicht erneut zählen.
            if (voraussichtlichBestanden.stream()
                .anyMatch(m ->m.getId().equals(arbeit.getId()))
            ){
                continue;
            }

            // Angebotssemester der Bachelorarbeit überprüfen.
            String zeitraum = Semesterzeitraum.berechnen(
                studienbeginn,
                semesterNr
            );

            Angebotssemester angebot = SemesterplanPruefungsService.ermittleAngebotssemester(arbeit);

            if (!SemesterplanPruefungsService.passtZumAngebotssemester(angebot, zeitraum)) {
                continue;
            }

            // Zuerst Voraussetzungen der Bachelorarbeit prüfen.
            List<Voraussetzung> voraussetzungenArbeit = belegungsregelService
            .wertePlanungsVoraussetzungenAus(
                arbeit,
                voraussichtlichBestanden,
                regeln
            );

            // Bachelorarbeit nur bei erfüllten NV und LP berücksichtigen.
            if (!ermittleFehlendeNotwendigeVoraussetzungen(voraussetzungenArbeit).isEmpty()) {
                continue;
            }

            List<Modul> erweitert =new ArrayList<>(voraussichtlichBestanden);

            // Bachelorarbeit für das anschließende Kolloquium berücksichtigen.
            erweitert.add(arbeit);

            return erweitert;
        }
        return voraussichtlichBestanden;
    }

    // Prüft ein Modul zu Beginn seines vorgesehenen Semesters.
    List<Voraussetzung> pruefeModulImSemester(
        Modul modul,
        String studienbeginn,
        int semesterNr,
        List<Modul> bestandeneModule,
        Map<Integer, List<Modul>> plan,
        Planungsregeln regeln
    ){
        List<Modul> voraussichtlichBestanden =
        ermittleVoraussichtlichBestandeneModule(
            bestandeneModule,
            plan,
            semesterNr
        );

        // Sonderregel für Bachelorarbeit und Abschlusskolloquium anwenden.
        voraussichtlichBestanden = ergaenzeBachelorarbeitImSelbenSemester(
            modul,
            studienbeginn,
            semesterNr,
            voraussichtlichBestanden,
            plan,
            regeln
        );

        return belegungsregelService.wertePlanungsVoraussetzungenAus(
            modul,
            voraussichtlichBestanden,
            regeln
        );
    }

    // Prüft die Voraussetzungen eines bereits aufbereiteten Semesterplans.
    Map<Long, List<Voraussetzung>> ermittlePlanungsvoraussetzungenAusPlan(
        Benutzerkonto user,
        Map<Integer, List<Modul>> plan
    ){
        // Tatsächlich bestandene Module ermitteln.
        List<Modul> bestandeneModule = belegungsregelService.ermittleBestandeneModule(
            user,
            fortschrittRepository.findAllForUser(user.getId())
        );

        return ermittlePlanungsvoraussetzungenAusPlan(
        user.getStudienjahrgang(),
        bestandeneModule,
        plan,
        ladePlanungsregeln(
            user.getStudienordnung().getId()
        )
        );
    }

    // Gemeinsame Prüfung für gespeicherte Pläne und neue Vorschläge.
    Map<Long, List<Voraussetzung>> ermittlePlanungsvoraussetzungenAusPlan(
        String studienbeginn,
        List<Modul> bestandeneModule,
        Map<Integer, List<Modul>> plan,
        Planungsregeln regeln
    ){
        Set<Long> bestandeneIds = bestandeneModule.stream()
        .map(Modul::getId)
        .collect(Collectors.toSet());

        Map<Long, List<Voraussetzung>> ergebnis = new LinkedHashMap<>();

        // Semester chronologisch prüfen.
        for (var semester : new TreeMap<>(plan).entrySet()) {

            for (Modul modul : semester.getValue()) {

                // Tatsächlich bestandene Module nicht erneut prüfen.
                if (bestandeneIds.contains(modul.getId())) {
                    continue;
                }

                ergebnis.put(
                    modul.getId(),
                    pruefeModulImSemester(
                        modul,
                        studienbeginn,
                        semester.getKey(),
                        bestandeneModule,
                        plan,
                        regeln
                    )
                );
            }
        }
        return ergebnis;
    }

    // Ermittelt fehlende Voraussetzungen, die eine Einplanung verhindern.
    List<Voraussetzung> ermittleFehlendeNotwendigeVoraussetzungen(
        List<Voraussetzung> voraussetzungen
    ) {
        return voraussetzungen.stream()
        .filter(v ->!v.erfuellt() && ("NV".equals(v.typ())
                || v.erforderlicheLp() != null
            )
        )
        .toList();
    }

    // Erstellt einen verständlichen Hinweis zur fehlenden Voraussetzung.
    SemesterplanVoraussetzungshinweis erstelleHinweis(Long modulId, Integer semesterNr, Voraussetzung voraussetzung){
        String typ = voraussetzung.typ();
        String begruendung;

        Integer fehlendeLp = null;

        // Fehlende LP-Voraussetzung
        if (voraussetzung.erforderlicheLp() != null) {
            typ = "LP";

            fehlendeLp = voraussetzung.erforderlicheLp() - voraussetzung.erreichteLp();

            begruendung = "Es werden mindestens " + voraussetzung.erforderlicheLp()
            + " LP benötigt. Voraussichtlich stehen " + voraussetzung.erreichteLp()
            + " LP zur Verfügung. Es fehlen noch " + fehlendeLp + " LP.";
        } else if ("NV".equals(typ)){
            begruendung =
            "Die notwendige Voraussetzung "
            + voraussetzung.beschreibung()
            + " ist voraussichtlich nicht erfüllt.";
        } else {
            begruendung =
            "Die empfohlene Voraussetzung "
            + voraussetzung.beschreibung()
            + " ist voraussichtlich nicht erfüllt.";
        }
        return new SemesterplanVoraussetzungshinweis(
            modulId,
            semesterNr,
            typ,
            begruendung,
            voraussetzung.erforderlicheLp(),
            voraussetzung.erreichteLp(),
            fehlendeLp
        );
    }

    // Liefert ausschließlich fehlende Voraussetzungen mit Begründung.
    @Transactional(readOnly = true)
    public List<SemesterplanVoraussetzungshinweis> ermittleHinweise( Benutzerkonto user, SemesterplanSaveRequest request) {
        Map<Integer, List<Modul>> plan = ladeGeplanteModule(user, request);
        Map<Long, List<Voraussetzung>> voraussetzungenNachModul =  ermittlePlanungsvoraussetzungenAusPlan(user, plan);

        return erstelleHinweiseAusPlan(plan, voraussetzungenNachModul);
    }

    // Erstellt Hinweise aus den bereits überprüften Voraussetzungen.
    List<SemesterplanVoraussetzungshinweis> erstelleHinweiseAusPlan(
        Map<Integer, List<Modul>> plan,
        Map<Long, List<Voraussetzung>> voraussetzungenNachModul
    ){
        List<SemesterplanVoraussetzungshinweis> hinweise = new ArrayList<>();

        for (var semester : plan.entrySet()
        ){
            for (Modul modul : semester.getValue()) {
                List<Voraussetzung> voraussetzungen
                = voraussetzungenNachModul.getOrDefault(modul.getId(), List.of());

                for (Voraussetzung v : voraussetzungen) {
                    if (!v.erfuellt()) {
                        hinweise.add(
                            erstelleHinweis(modul.getId(), semester.getKey(), v)
                        );
                    }
                }
            }
        }
        return hinweise;
    }
}
