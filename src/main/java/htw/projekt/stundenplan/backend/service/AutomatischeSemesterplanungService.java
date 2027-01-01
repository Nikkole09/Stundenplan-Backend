package htw.projekt.stundenplan.backend.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import htw.projekt.stundenplan.backend.dto.semesterplan.SemesterplanPlanungshinweis;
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
}
