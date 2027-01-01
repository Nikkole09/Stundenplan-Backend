package htw.projekt.stundenplan.backend.service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import htw.projekt.stundenplan.backend.dto.semesterplan.SemesterplanPlanungshinweis;
import htw.projekt.stundenplan.backend.entity.Modul;

// Enthält das Ergebnis des automatischen Planungsalgorithmus
public record AutomatischerPlanungsvorschlag(
    Planungskonfiguration konfiguration,

    String studienordnung,
    String studienbeginn,

    int planungsstart,

    Map<Integer, List<Modul>> semester,
    Map<Integer, Integer> lpJeSemester,

    Set<Long> neueModulIds,

    List<SemesterplanPlanungshinweis> planungshinweise,
    List<NichtEinplanbaresModul> nichtEinplanbareModule,

    Abschlussprognose abschlussprognose
){
    // Schützt die Planstruktur vor direkten Änderungen.
    public AutomatischerPlanungsvorschlag {

        Map<Integer, List<Modul>> planKopie = new TreeMap<>();

        semester.forEach(
            (semesterNr, semesterModule) ->
            planKopie.put(
                semesterNr, List.copyOf(semesterModule)
            )
        );

        semester = Collections.unmodifiableMap(planKopie);

        lpJeSemester = Collections.unmodifiableMap( new TreeMap<>(lpJeSemester));

        neueModulIds = Set.copyOf(neueModulIds);

        planungshinweise = List.copyOf(planungshinweise);

        nichtEinplanbareModule = List.copyOf(nichtEinplanbareModule);
    }

    // Enthält ein nicht einplanbares Modul mit seinen Gründen.
    public record NichtEinplanbaresModul(Modul modul, List<String> gruende){
        public NichtEinplanbaresModul {
            gruende = List.copyOf(gruende);
        }
    }

    // Enthält die voraussichtliche Dauer des Studiums.
    public record Abschlussprognose(
        Integer voraussichtlicheStudiendauer,
        Integer letztesBelegtesSemester,
        boolean bereitsAbgeschlossen
    ){
    }
}
