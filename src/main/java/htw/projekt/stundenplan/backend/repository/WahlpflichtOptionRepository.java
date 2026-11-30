package htw.projekt.stundenplan.backend.repository;
import java.util.List;
import htw.projekt.stundenplan.backend.entity.WahlpflichtOption;
import htw.projekt.stundenplan.backend.entity.WahlpflichtOptionId;
import org.springframework.data.jpa.repository.JpaRepository;

// Repository für Speichern und Suchen
public interface WahlpflichtOptionRepository extends JpaRepository<WahlpflichtOption, WahlpflichtOptionId> {
    // Zeigt, welche Module für die Wahlpflichtplätze gewählt werden können.
    List<WahlpflichtOption> findBySlotModulStudienordnungId(
        Long studienordnungId);
}
