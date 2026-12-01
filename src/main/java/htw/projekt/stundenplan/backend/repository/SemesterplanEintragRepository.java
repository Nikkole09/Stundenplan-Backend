package htw.projekt.stundenplan.backend.repository;

import htw.projekt.stundenplan.backend.entity.SemesterplanEintrag;
import htw.projekt.stundenplan.backend.entity.SemesterplanId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// Repository für Speichern und Suchen.
public interface SemesterplanEintragRepository extends JpaRepository<SemesterplanEintrag, SemesterplanId> {

    //Zählt die geplanten Module einer Benutzerin.
    long countByBenutzerId(Long benutzerId);

    //Zählt die unterschiedlichen geplanten Semester.
    @Query("""
    SELECT COUNT(DISTINCT e.semesterNr)
    FROM SemesterplanEintrag e
    WHERE e.benutzer.id = :benutzerId
    """)
    long countPlannedSemesters(@Param("benutzerId") Long benutzerId);
}
