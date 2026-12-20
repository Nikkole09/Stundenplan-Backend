package htw.projekt.stundenplan.backend.repository;
import htw.projekt.stundenplan.backend.enums.Rolle;
import java.util.List;
import htw.projekt.stundenplan.backend.entity.Benutzerkonto;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import htw.projekt.stundenplan.backend.dto.BenutzerkontoResponse;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// Repository für Benutzerdaten lesen/Speichern und Suchen (datenbankzugriffe)
//Spring Boot sind  Standard-CRUD-Methoden wie save(), findById(), findAll(), deleteById())...

// und Spring Data JPA erzeugt daraus automatisch die passende Datenbankabfrage für das Feld email

public interface BenutzerkontoRepository extends JpaRepository<Benutzerkonto, Long> {//spring erstelltdie abfrage autom
    Optional<Benutzerkonto> findByEmail(String email);          //sucht ein benutzerkonto anhand seiner E-mail optional
    
    Optional<Benutzerkonto> findByEmailIgnoreCase(String email);


    Optional<Benutzerkonto> findByBestaetigungsToken(String token);


// Sucht alle Studierenden einer Kohorte.
    List<Benutzerkonto> findByStudienjahrgangAndRolle(
    String studienjahrgang, Rolle rolle);

    // Lädt nur die benötigten Kontodaten für die Admin-Übersicht
    @Query("""
        SELECT new htw.projekt.stundenplan.backend.dto.BenutzerkontoResponse(
            b.id, b.name, b.email, b.rolle
        )
        FROM Benutzerkonto b
        WHERE b.rolle IN :rollen
        ORDER BY b.name ASC, b.id ASC
        """)
    List<BenutzerkontoResponse> findKontenByRollen(
            @Param("rollen") List<Rolle> rollen);
}