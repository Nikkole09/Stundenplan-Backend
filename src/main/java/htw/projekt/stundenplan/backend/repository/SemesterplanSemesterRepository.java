package htw.projekt.stundenplan.backend.repository;

import htw.projekt.stundenplan.backend.entity.SemesterplanSemester;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

// Datenbankzugriff auf persönliche Semester.
public interface SemesterplanSemesterRepository
        extends JpaRepository<SemesterplanSemester, Long> {

    // Lädt die persönlichen Semester einer Studentin
    // chronologisch nach Semesterzahl.
    List<SemesterplanSemester>
        findByBenutzer_IdOrderBySemesterNrAsc(Long benutzerId);
}