package htw.projekt.stundenplan.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import htw.projekt.stundenplan.backend.entity.ModulLpVoraussetzung;


/**
 * Repository zur Verwaltung der LP-Voraussetzungen von Modulen.
 */
public interface ModulLpVoraussetzungRepository
        extends JpaRepository<ModulLpVoraussetzung, Long> {

    // Alle LP-Voraussetzungen eines bestimmten Moduls abrufen.
    List<ModulLpVoraussetzung> findByModul_Id(Long modulId);

    // Prüfen, ob ein Modul bereits LP-Voraussetzungen besitzt.
    boolean existsByModul_Id(Long modulId);

// Alle LP-Voraussetzungen einer Studienordnung gemeinsam laden.
    @Query("""
        SELECT v FROM ModulLpVoraussetzung v
        JOIN FETCH v.modul m
        WHERE m.studienordnung.id = :studienordnungId
        """)
    List<ModulLpVoraussetzung> findAllByStudienordnungId(
            @Param("studienordnungId") Long studienordnungId);
}

