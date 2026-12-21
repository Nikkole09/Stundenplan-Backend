/**
 * Lädt und formt Daten für die Dashboard-Antwort
 *
 * @author Israa Alnaddaf
*/

package htw.projekt.stundenplan.backend.service;

import htw.projekt.stundenplan.backend.dto.dashboard.DashboardModule;
import htw.projekt.stundenplan.backend.dto.dashboard.DashboardModule.Voraussetzung;
import htw.projekt.stundenplan.backend.dto.dashboard.DashboardSemester;
import htw.projekt.stundenplan.backend.entity.Benutzerkonto;
import htw.projekt.stundenplan.backend.entity.Fortschritt;
import htw.projekt.stundenplan.backend.entity.Modul;
import htw.projekt.stundenplan.backend.enums.FortschrittStatus;
import htw.projekt.stundenplan.backend.repository.FortschrittRepository;
import htw.projekt.stundenplan.backend.repository.ModulRepository;
import htw.projekt.stundenplan.backend.repository.SemesterplanEintragRepository;
import htw.projekt.stundenplan.backend.dto.dashboard.DashboardModulePart;
import htw.projekt.stundenplan.backend.entity.ModulTeil;
import htw.projekt.stundenplan.backend.dto.dashboard.ModuleStatusRequest;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;


import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class DashboardService {
    private final ModulRepository modulRepository;
    private final FortschrittRepository fortschrittRepository;
    private final SemesterplanEintragRepository semesterplanRepository;
    private final BelegungsregelService belegungsregelService;

    public DashboardService( ModulRepository modulRepository, FortschrittRepository fortschrittRepository, SemesterplanEintragRepository semesterplanRepository, BelegungsregelService belegungsregelService)
    {
        this.modulRepository = modulRepository;
        this.fortschrittRepository = fortschrittRepository;
        this.semesterplanRepository = semesterplanRepository;
        this.belegungsregelService = belegungsregelService;
    }

    // Verwendet die bereits ausgewerteten LP-Regeln ohne neue Grenzwerte.
    public List<htw.projekt.stundenplan.backend.dto.dashboard.DashboardResponse.LpFortschritt> ermittleLpFortschritt(Benutzerkonto user, List<DashboardModule> module) {
        List<String> ziele = switch (user.getStudienordnung().getKennung()) {
            case "17/14" -> List.of("B42", "B64");
            case "08/24" -> List.of("B43", "B66");
            default -> List.of();
        };
        return ziele.stream().flatMap(nummer -> module.stream().filter(m -> nummer.equals(m.nummer())))
            .flatMap(m -> m.voraussetzungen().stream().filter(v -> v.erforderlicheLp() != null)
                .map(v -> new htw.projekt.stundenplan.backend.dto.dashboard.DashboardResponse.LpFortschritt(
                    m.name(), m.nummer(), v.erforderlicheLp(), v.erreichteLp(),
                    Math.max(0, v.erforderlicheLp() - v.erreichteLp())))).toList();
    }

    // Anzahl der eingeplanten Semester.
    @Transactional(readOnly = true)
    public long countPlannedSemesters(Benutzerkonto user) {
        return semesterplanRepository.countPlannedSemesters(user.getId());
    }

    // Anzahl der eingeplanten Module.
    @Transactional(readOnly = true)
    public long countPlannedModules(Benutzerkonto user) {
        return semesterplanRepository.countByBenutzerId(user.getId());
    }


    /**
     * Lädt alle module aus der Studienordnung der Benutzerin.
     * Fortschritte werden nur für diese Benutzerin geladen.
     *
     * @param user angemeldete Benutzerin
     * return Module mit sichtbarem Status
    */
@Transactional(readOnly = true)
public List<DashboardModule> loadModules(Benutzerkonto user) {
    return loadModules(user, false);
}

// Lädt auch die Wahlpflichtmodule für den persönlichen Semesterplan.
@Transactional(readOnly = true)
public List<DashboardModule> loadSemesterplanModules(Benutzerkonto user) {
    return loadModules(user, true);
}

// Gemeinsame Lademethode für Dashboard und Semesterplan.
private List<DashboardModule> loadModules(
        Benutzerkonto user,
        boolean mitWahlpflichtkatalog) {
    //ermittle die studienordung der Studentin,damit nur die passende module laden
    Long studienordnungId = user.getStudienordnung().getId();

     // Alle Module einschließlich ihrer Teilmodule laden.
    List<Modul> module = modulRepository
    .findDashboardModulesWithParts(studienordnungId);

     // Nach Semester und Modulnummer sortieren.
    module.sort(
        Comparator.comparing(Modul::getSemester)
        .thenComparing(Modul::getNummer));

    // Persönliche Fortschritte einmal laden.
    List<Fortschritt> fortschritte =
        fortschrittRepository.findAllForUser(user.getId());

    Map<Long, Fortschritt> fortschrittNachModul =//lädt die persönlicheNoten -> hirim service werden die daten zsm geführt
    fortschritte.stream()
            .collect(Collectors.toMap(
                f -> f.getModul().getId(),
                Function.identity()
            ));

     // Separate WP-Katalogeinträge nicht als Pflichtmodule anzeigen.
    List<Modul> dashboardModule = module.stream()
        .filter(modul -> mitWahlpflichtkatalog
                || !modul.getNummer().matches("(?i)WP\\d+"))
        .toList();

     // Voraussetzungen aller Dashboard-Module gemeinsam ermitteln.
    Map<Long, List<Voraussetzung>> voraussetzungenNachModul =
        belegungsregelService.ermittleDashboardVoraussetzungen(
            user, dashboardModule, fortschritte
        );

    return dashboardModule.stream()
        .map(modul -> toDashboardModule(
            modul,
            fortschrittNachModul.get(modul.getId()),
            voraussetzungenNachModul.getOrDefault(
                modul.getId(), List.of()
            )
        ))
        .toList();
    }

   // Übersetzt den Datenbankstatus in den verdtändlichen API-Status
   private String toApiStatus(FortschrittStatus status){
    if (status == null)
    {
        return "OFFEN";
    }
    return status == FortschrittStatus.NICHT_BESTANDEN ? "DURCHGEFALLEN" : status.name();
   }

   //Wandelt ein Datenbankmodul in ein Dashboard-DTO um.
   private DashboardModule toDashboardModule(Modul modul,Fortschritt fortschritt, List<Voraussetzung> voraussetzungen) {
        // Die Teilmodule werden separat sortiert.
        List<DashboardModulePart> teile = modul.getTeile()
        .stream().sorted(Comparator.comparing(ModulTeil::getNummer))
        .map(teil -> new DashboardModulePart(
        teil.getNummer(),teil.getName()))
        .toList();

        String status = fortschritt == null? "OFFEN": toApiStatus(fortschritt.getStatus());
        return new DashboardModule(
            modul.getId(),
            modul.getNummer(),
            modul.getName(),
            modul.getEcts(),
            modul.getSemester(),
            status,
            fortschritt == null ? null : fortschritt.getNote(),
            teile,
            voraussetzungen
        );
    }

    /**
    * Erstellt die Semesterübersicht anhand der Regelstudienzeit.
    *
    * Alle vorgesehenen Semester werden angezeigt, auch wenn in der Datenbank noch keine Module
    * für ein Semester hinterlegt sind.
    */
   public List<DashboardSemester> groupBySemester(List<DashboardModule> module, int semesterCount) 
   {
    return java.util.stream.IntStream.rangeClosed(1, semesterCount)
    .mapToObj(semester -> {List<DashboardModule> semesterModules = module.stream()
        .filter(modul -> modul.semester() == semester).toList();
        return new DashboardSemester(
            semester, semesterModules);
        })
        .toList();
    }

    /**
 * Berechnet die gesamten LP aller bestandenen Module
 */
public int calculateCompletedEcts(List<DashboardModule> module) {

    return module.stream()
            .filter(this::isPassed)
            .mapToInt(DashboardModule::ects)
            .sum();
}

/**
 * Berechnet den Notendurchschnitt.
 * Es werden nur bestandene Module mit gültiger Note
 * Module mit mehr LP haben mehr gewicht
 */
public BigDecimal calculateWeightedAverage(
        List<DashboardModule> module) {

    BigDecimal weightedSum = BigDecimal.ZERO;
    int gradedEcts = 0;

    for (DashboardModule modul : module) {

        // Nur bestandene Module mit Note berücksichtigen.
        if (!isPassed(modul) || modul.note() == null) {
            continue;
        }

        BigDecimal ects = BigDecimal.valueOf(modul.ects());

        BigDecimal weightedGrade = modul.note()
                .multiply(ects);

        weightedSum = weightedSum.add(weightedGrade);
        gradedEcts += modul.ects();
    }

    // Ohne benotete Module gibt es keinen Durchschnitt.
    if (gradedEcts == 0) {
        return null;
    }

    return weightedSum.divide(
            BigDecimal.valueOf(gradedEcts),
            2,
            RoundingMode.HALF_UP
    );
}

/**
 * Prüft, ob ein Modul den Status bestanden wurde.
 */
private boolean isPassed(DashboardModule modul) {

    return "BESTANDEN".equals(modul.status());
}

/**
 * Speichert den Status eines Moduls.
 *
 * Es dürfen nur Module aus der eigenen Studienordnung
 * verändert werden.
*/
@Transactional
public void saveModuleStatus(Benutzerkonto user, Long moduleId, ModuleStatusRequest request) {
    // Benutzer muss eine Studienordnung besitzen.
    if (user.getStudienordnung() == null) {
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Keine Studienordnung zugeordnet.");
    }

    // Modul aus der Datenbank laden.
    Modul modul = modulRepository.findById(moduleId)
    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Modul nicht gefunden."));

    // Prüfen, ob das Modul zur Studienordnung gehört.
    if (!modul.getStudienordnung().getId().equals(user.getStudienordnung().getId())) {
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Dieses Modul gehört nicht zur Studienordnung.");
    }

    // API-Status in Datenbankstatus übersetzen.
    FortschrittStatus status;

    try {
        String requestedStatus = request.status();
        if ("DURCHGEFALLEN".equals(requestedStatus)) {
            status = FortschrittStatus.NICHT_BESTANDEN;
        } else {
            status = FortschrittStatus.valueOf(requestedStatus);
        }

    } catch (IllegalArgumentException | NullPointerException _) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ungültiger Modulstatus.");
    }

    // Note prüfen.
    BigDecimal note = request.note();

    if (note != null && (note.compareTo(BigDecimal.ONE) < 0 || note.compareTo(new BigDecimal("4.0")) > 0)) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Die Note muss zwischen 1,0 und 4,0 liegen.");
    }

    // Nur bestandene Module erhalten eine Note.
    if (status != FortschrittStatus.BESTANDEN) {
        note = null;
    }

    // Bereits vorhandenen Fortschritt laden.
    Fortschritt fortschritt = fortschrittRepository
    .findById(new htw.projekt.stundenplan.backend.entity.FortschrittId(
        user.getId(), moduleId))
        .orElseGet(() -> new Fortschritt(user, modul)
    );

  // Notwendige Voraussetzungen bei einer neuen Belegung prüfen.
  if (status == FortschrittStatus.BELEGT && fortschritt.getStatus() != FortschrittStatus.BELEGT) {
    belegungsregelService.pruefeBelegung(user, modul);}

    // Änderungen nur nach erfolgreicher Prüfung speichern.
    fortschritt.setStatus(status);
    fortschritt.setNote(note);

    fortschrittRepository.save(fortschritt);
}
}
