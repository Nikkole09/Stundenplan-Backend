package htw.projekt.stundenplan.backend.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import htw.projekt.stundenplan.backend.entity.Modul;
import io.swagger.v3.oas.annotations.servers.Server;

@Server
public class AutomatischeSemesterplanungService {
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
}
