package htw.projekt.stundenplan.backend.repository;

import htw.projekt.stundenplan.backend.entity.ModulVoraussetzung;
import htw.projekt.stundenplan.backend.entity.ModulVoraussetzungId;
import htw.projekt.stundenplan.backend.enums.VoraussetzungTyp;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * Repository für Modulvoraussetzungen (CRUD-Operationen)
 * Nutzt den kombinierten Schlüssel (ModulVoraussetzungId), da die Tabelle 
 * aus zwei verknüpften Modul-IDs besteht
 */
public interface ModulVoraussetzungRepository
        extends JpaRepository<ModulVoraussetzung, ModulVoraussetzungId> {

                // Lädt die Voraussetzungen eines Moduls nach ihrem Typ
                List<ModulVoraussetzung> findByModul_IdAndVoraussetzungTyp(
                        Long modulId, VoraussetzungTyp voraussetzungTyp);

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