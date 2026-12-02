package htw.projekt.stundenplan.backend.repository;
import htw.projekt.stundenplan.backend.enums.Rolle;
import java.util.List;
import htw.projekt.stundenplan.backend.entity.Benutzerkonto;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;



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
}
