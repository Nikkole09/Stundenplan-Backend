package htw.projekt.stundenplan.backend.repository;

import htw.projekt.stundenplan.backend.entity.ModulVoraussetzung;
import htw.projekt.stundenplan.backend.entity.ModulVoraussetzungId;
import htw.projekt.stundenplan.backend.enums.VoraussetzungTyp;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Repository für Modulvoraussetzungen (CRUD-Operationen)
 * Nutzt den kombinierten Schlüssel (ModulVoraussetzungId), da die Tabelle 
 * aus zwei verknüpften Modul-IDs besteht
 */
public interface ModulVoraussetzungRepository
        extends JpaRepository<ModulVoraussetzung, ModulVoraussetzungId> {

                // Lädt die Voraussetzungen eines Moduls nach ihrem Typ
                List<ModulVoraussetzung> findByModul_IdAndVoraussetzungTyp(Long modulId, VoraussetzungTyp voraussetzungTyp);
}