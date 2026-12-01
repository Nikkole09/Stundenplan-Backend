/**
 * Lädt und formt Daten für die Dashboard-Antwort
 *
 * @author Israa Alnaddaf
*/

package htw.projekt.stundenplan.backend.service;

import htw.projekt.stundenplan.backend.dto.dashboard.DashboardModule;
import htw.projekt.stundenplan.backend.dto.dashboard.DashboardSemester;
import htw.projekt.stundenplan.backend.entity.Benutzerkonto;
import htw.projekt.stundenplan.backend.entity.Fortschritt;
import htw.projekt.stundenplan.backend.entity.Modul;
import htw.projekt.stundenplan.backend.enums.FortschrittStatus;
import htw.projekt.stundenplan.backend.repository.FortschrittRepository;
import htw.projekt.stundenplan.backend.repository.ModulRepository;
import htw.projekt.stundenplan.backend.dto.dashboard.DashboardModulePart;
import htw.projekt.stundenplan.backend.entity.ModulTeil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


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

    public DashboardService( ModulRepository modulRepository, FortschrittRepository fortschrittRepository)
    {
        this.modulRepository = modulRepository;
        this.fortschrittRepository = fortschrittRepository;
    }

    /**
     * Lädt alle module aus der Studienordnung der Benutzerin.
     * Fortschritte werden nur für diese Benutzerin geladen.
     *
     * @param user angemeldete Benutzerin
     * return Module mit sichtbarem Status
    */
   @Transactional (readOnly = true)
   public List<DashboardModule> loadModules(Benutzerkonto user)
   {
    //ermittle die studienordung der Studentin,damit nur die passende module laden
     Long studienordnungId = user.getStudienordnung().getId();

     // Alle Module einschließlich ihrer Teilmodule laden.
     List<Modul> module = modulRepository
     .findDashboardModulesWithParts(studienordnungId);

     // Nach Semester und Modulnummer sortieren.
     module.sort(
        Comparator.comparing(Modul::getSemester)
        .thenComparing(Modul::getNummer));

     Map<Long, Fortschritt> fortschrittNachModul =//lädt die persönlicheNoten -> hirim service werden die daten zsm geführt
     fortschrittRepository.findAllForUser(user.getId())
     .stream()
     .collect(Collectors.toMap(f -> f.getModul().getId(), Function.identity()));

     return module.stream()
     .filter(modul -> !modul.getNummer().matches("(?i)WP\\d+")) //Separate WP-Katalogeinträge nicht als Pflicht anzeigen.
     .map(modul -> toDashboardModule(modul, fortschrittNachModul.get(modul.getId())))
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
   private DashboardModule toDashboardModule(Modul modul,Fortschritt fortschritt) {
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
            teile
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
}
