package htw.projekt.stundenplan.backend.repository;

import htw.projekt.stundenplan.backend.entity.SemesterplanEintrag;
import htw.projekt.stundenplan.backend.entity.SemesterplanId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

// Repository für Speichern und Suchen.
public interface SemesterplanEintragRepository extends JpaRepository<SemesterplanEintrag, SemesterplanId> {

    //Zählt die geplanten Module einer Benutzerin.
    long countByBenutzerId(Long benutzerId);

    // Ermittelt alle geplanten Semester einschließlich leerer Semester.
    // UNION verhindert, dass Semester doppelt berücksichtigt werden.
    @Query(value = """
    SELECT semester_nr
    FROM semesterplan_semester
    WHERE benutzer_id = :benutzerId

    UNION

    SELECT semester_nr
    FROM semesterplan_eintrag
    WHERE benutzer_id = :benutzerId

    ORDER BY semester_nr
    """, nativeQuery = true)
List<Integer> findPlannedSemesterNumbers(
    @Param("benutzerId") Long benutzerId
);


    
    // Zählt alle unterschiedlichen persönlichen Semester.
    default long countPlannedSemesters(Long benutzerId){
        return  findPlannedSemesterNumbers(benutzerId).size();
    }

    // Ermittelt die IDs aller bereits eingeplanten Module einer Benutzerin.
@Query("""
    SELECT e.modul.id
    FROM SemesterplanEintrag e
    WHERE e.benutzer.id = :benutzerId
    """)
List<Long> findPlannedModuleIds(
    @Param("benutzerId") Long benutzerId
);

// Prüft, ob ein Modul bereits im persönlichen Semesterplan vorhanden ist.
boolean existsByBenutzer_IdAndModul_Id(
    Long benutzerId,
    Long modulId
);

// Lädt alle gespeicherten Modulzuordnungen der Benutzerin.
@Query("""
    SELECT e
    FROM SemesterplanEintrag e
    JOIN FETCH e.modul
    WHERE e.benutzer.id = :benutzerId
    ORDER BY e.semesterNr,
        CASE WHEN e.position IS NULL THEN 1 ELSE 0 END,
        e.position,
        e.modul.nummer
    """)
List<SemesterplanEintrag> findAllForUser(
        @Param("benutzerId") Long benutzerId
);
}
