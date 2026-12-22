package htw.projekt.stundenplan.backend.repository;

import htw.projekt.stundenplan.backend.entity.Fortschritt;
import htw.projekt.stundenplan.backend.entity.FortschrittId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import htw.projekt.stundenplan.backend.enums.Rolle;


import htw.projekt.stundenplan.backend.entity.Benutzerkonto;
import htw.projekt.stundenplan.backend.enums.FortschrittStatus;
import java.util.List;

// Repository für Speichern und Suchen.
public interface FortschrittRepository
        extends JpaRepository<Fortschritt, FortschrittId> {
        /**
        * Lädt nur Fortschritte der angemeldeten Benutzerin.
        * Das Modul wird direkt mitgeladen.
        *
        * @param benutzerId Id des Benutzerkontos
        * return Fortschritte der Benutzerin
        */
       @Query ("""
        Select f from Fortschritt f
        join fetch f.modul m
        where f.benutzer.id = :benutzerId
        """)
        List<Fortschritt> findAllForUser(
                @Param("benutzerId") Long benutzerId
        );
// Sucht die Lernfortschritte der ausgewählten Personen nach Status       
List<Fortschritt> findByBenutzerInAndStatus(
        List<Benutzerkonto> benutzer,
        FortschrittStatus status);

// Lädt die Moduleinträge der Studierenden aus der ausgewählten Kohorte
List<Fortschritt> findByBenutzerIn(
        List<Benutzerkonto> benutzer);

// Ladet die Einträge für die Modulstatistik
@Query("""
    SELECT f
    FROM Fortschritt f
    JOIN FETCH f.modul m
    WHERE m.studienordnung.id = :studienordnungId
      AND f.benutzer.studienordnung.id = :studienordnungId
      AND f.benutzer.rolle = :rolle
      AND f.status = :status
      AND m.semester BETWEEN 1 AND 3
    """)
List<Fortschritt> findFuerModulstatistik(
        @Param("studienordnungId") Long studienordnungId,
        @Param("rolle") Rolle rolle,
        @Param("status") FortschrittStatus status
);


}