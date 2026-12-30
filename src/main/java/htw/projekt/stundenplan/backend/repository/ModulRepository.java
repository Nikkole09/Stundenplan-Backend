package htw.projekt.stundenplan.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import htw.projekt.stundenplan.backend.dto.AdminModulResponse;
import htw.projekt.stundenplan.backend.entity.Modul;


/**
 *  Repository für CRUD-Zugriff auf Module (unser Datenbank-Helfer)
 * kümmert sich also automatisch darum, dass wir Module speichern, 
 * abrufen, verändern oder löschen können nenen wir-> CRUD-Operationen)
 */
public interface ModulRepository extends JpaRepository<Modul, Long> {

    /**
     * Holt eine Liste mit allen Modulen heraus, die zu einer bestimmten Studienordnung gehören. 
     * Dafür übergeben wir einfach die ID der Studienordnung (z. B. von der StuPO 2024)
     */
    List<Modul> findByStudienordnungId(Long studienordnungId);


    // Liefert die Module einer Studienordnung sortiert nach Semester und Nummer.
    List<Modul> findByStudienordnungIdOrderBySemesterAscNummerAsc(
    Long studienordnungId);

    /**
    * Lädt alle Module einer Studienordnung zusammen
    * mit ihren Teilmodulen.
    *
    * Die Studienordnung wird über ihre ID eingeschränkt.
    */
    @Query("""
        SELECT DISTINCT m
        FROM Modul m
        LEFT JOIN FETCH m.teile
        WHERE m.studienordnung.id = :studienordnungId
    """)

    List<Modul> findDashboardModulesWithParts(
        @Param("studienordnungId") Long studienordnungId
    );

    // Modul über die Nummer finden, z.B. B1
    Optional<Modul> findByStudienordnungIdAndNummer(Long studienordnungId, String nummer);

    // Modul über den Namen finden, weil in der PDF keine Nummer steht
    Optional<Modul> findByStudienordnungIdAndNameIgnoreCase(Long studienordnungId, String name);
    /**
 * Liefert alle Module für die administrative Modulübersicht.
 */
@Query("""
    SELECT new htw.projekt.stundenplan.backend.dto.AdminModulResponse(
        m.id,
        m.nummer,
        m.name,
        m.semester,
        m.modulTyp,
        m.ects,
        m.studienordnung.id,
        m.studienordnung.kennung,
        m.angebotssemester
    )
    FROM Modul m
    ORDER BY m.studienordnung.id, m.semester, m.nummer
    """)
List<AdminModulResponse> findAllAdminModules();

// Prüft beim Erstellen, ob die Modulnummer
// innerhalb derselben Studienordnung bereits existiert.
boolean existsByStudienordnungIdAndNummer(
    Long studienordnungId,
    String nummer
);

// Prüft beim Bearbeiten, ob ein anderes Modul
// dieselbe Modulnummer innerhalb der Studienordnung besitzt.
boolean existsByStudienordnungIdAndNummerAndIdNot(
    Long studienordnungId,
    String nummer,
    Long id
);

/**
 * Prüft, ob ein Modul noch durch andere Daten
 * verwendet wird und deshalb nicht gelöscht werden darf.
 */
@Query("""
    SELECT CASE WHEN COUNT(m) > 0 THEN true ELSE false END
    FROM Modul m
    WHERE m.id = :modulId
    AND (
        EXISTS (
            SELECT f FROM Fortschritt f
            WHERE f.modul.id = :modulId
        )
        OR EXISTS (
            SELECT s FROM SemesterplanEintrag s
            WHERE s.modul.id = :modulId
        )
        OR EXISTS (
            SELECT v FROM ModulVoraussetzung v
            WHERE v.modul.id = :modulId
            OR v.vorausgesetztesModul.id = :modulId
        )
        OR EXISTS (
            SELECT lp FROM ModulLpVoraussetzung lp
            WHERE lp.modul.id = :modulId
        )
        OR EXISTS (
            SELECT w FROM WahlpflichtAuswahl w
            WHERE w.slotModul.id = :modulId
            OR w.wahlModul.id = :modulId
        )
        OR EXISTS (
            SELECT o FROM WahlpflichtOption o
            WHERE o.slotModul.id = :modulId
            OR o.wahlModul.id = :modulId
        )
    )
    """)
boolean hatAbhaengigkeiten(@Param("modulId") Long modulId);
}

