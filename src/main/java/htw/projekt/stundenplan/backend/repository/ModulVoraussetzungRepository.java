package htw.projekt.stundenplan.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import htw.projekt.stundenplan.backend.entity.ModulVoraussetzung;
import htw.projekt.stundenplan.backend.entity.ModulVoraussetzungId;
import htw.projekt.stundenplan.backend.enums.VoraussetzungTyp;

/**
 * Repository für Modulvoraussetzungen (CRUD-Operationen).
 * Nutzt den kombinierten Schlüssel aus zwei Modul-IDs.
 */
public interface ModulVoraussetzungRepository
        extends JpaRepository<ModulVoraussetzung, ModulVoraussetzungId> {

    // Lädt die Voraussetzungen eines Moduls nach ihrem Typ.
    List<ModulVoraussetzung> findByModul_IdAndVoraussetzungTyp(
            Long modulId, VoraussetzungTyp voraussetzungTyp);

    // Lädt alle NV- und EV-Voraussetzungen eines bestimmten Moduls.
    List<ModulVoraussetzung> findByModul_Id(Long modulId);

    // Prüft, ob eine Modulabhängigkeit bereits vorhanden ist.
    boolean existsByModul_IdAndVorausgesetztesModul_Id(
            Long modulId, Long vorausgesetztesModulId);

    // Lädt alle Modulvoraussetzungen einer Studienordnung gemeinsam.
    @Query("""
            SELECT v FROM ModulVoraussetzung v
            JOIN FETCH v.modul m
            JOIN FETCH v.vorausgesetztesModul
            WHERE m.studienordnung.id = :studienordnungId
            """)
    List<ModulVoraussetzung> findAllByStudienordnungId(
            @Param("studienordnungId") Long studienordnungId
    );
}