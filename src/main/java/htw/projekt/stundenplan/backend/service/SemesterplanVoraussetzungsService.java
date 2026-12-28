package htw.projekt.stundenplan.backend.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import htw.projekt.stundenplan.backend.dto.semesterplan.SemesterplanSaveRequest;
import htw.projekt.stundenplan.backend.entity.Benutzerkonto;
import htw.projekt.stundenplan.backend.entity.Modul;
import htw.projekt.stundenplan.backend.repository.ModulRepository;

@Service
public class SemesterplanVoraussetzungsService {
    private final ModulRepository modulRepository;

    public SemesterplanVoraussetzungsService(ModulRepository modulRepository){
        this.modulRepository = modulRepository;
    }

    // Bereitet die übermittelten Semester und Modulzuordnungen auf.
    private Map<Integer, List<Modul>> ladeGeplanteModule(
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
}
