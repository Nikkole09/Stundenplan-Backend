package htw.projekt.stundenplan.backend.service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import htw.projekt.stundenplan.backend.entity.Fortschritt;
import htw.projekt.stundenplan.backend.entity.Modul;

// Enthält die individuellen Ausgangsdaten der automatischen Planung.
public record Planungsgrundlage(
    Long studienordnungId,
    String studienordnung,
    String studienbeginn,
    Integer regelstudienzeit,
    Integer gesamtLp,

    List<Modul> module,
    List<Fortschritt> studienleistungen,
    List<Modul> bestandeneModule,

    Map<Integer, List<Modul>> gespeicherterPlan,

    List<Modul> offeneModule
){
    // Schützt die enthaltenen Listen und die Planstruktur vor versehentlichen Änderungen.
    public Planungsgrundlage {

        module = List.copyOf(module);

        studienleistungen = List.copyOf(studienleistungen);

        bestandeneModule = List.copyOf(bestandeneModule);

        offeneModule = List.copyOf(offeneModule);

        Map<Integer, List<Modul>> planKopie = new TreeMap<>();

        gespeicherterPlan.forEach((semesterNr, semesterModule) -> planKopie.put(
                semesterNr, List.copyOf(semesterModule)
            )
        );

        gespeicherterPlan = Collections.unmodifiableMap(planKopie);
    }
}
