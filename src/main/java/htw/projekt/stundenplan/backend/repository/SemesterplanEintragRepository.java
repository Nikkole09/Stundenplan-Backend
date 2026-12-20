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
}
