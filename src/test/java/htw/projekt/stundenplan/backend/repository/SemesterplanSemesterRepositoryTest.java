package htw.projekt.stundenplan.backend.repository;

import htw.projekt.stundenplan.backend.entity.Benutzerkonto;
import htw.projekt.stundenplan.backend.entity.Modul;
import htw.projekt.stundenplan.backend.entity.SemesterplanEintrag;
import htw.projekt.stundenplan.backend.entity.SemesterplanSemester;
import htw.projekt.stundenplan.backend.entity.Studienordnung;
import htw.projekt.stundenplan.backend.enums.Rolle;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
@EnabledIfEnvironmentVariable(
    named = "DB_URL",
    matches = "jdbc:postgresql://localhost:5432/semesterplan_test"
)
class SemesterplanSemesterRepositoryTest {

    @Autowired
    private SemesterplanSemesterRepository semesterRepository;

    @Autowired
    private SemesterplanEintragRepository eintragRepository;

    @Autowired
    private BenutzerkontoRepository benutzerRepository;

    @Autowired
    private StudienordnungRepository studienordnungRepository;

    @Autowired
    private ModulRepository modulRepository;

    @Autowired
    private EntityManager entityManager;

    // Verwendet die vorhandene StuPO aus der Datenbank.
    private Benutzerkonto erstelleTestBenutzerin() {

        Studienordnung ordnung = studienordnungRepository
            .findByKennung("08/24")
            .orElseThrow();

        return benutzerRepository.save(
            new Benutzerkonto(
                "Teststudentin",
                UUID.randomUUID() + "@example.test",
                "test-password-hash",
                Rolle.ROLE_STUDENT,
                ordnung,
                "WiSe 2024/25"
            )
        );
    }

    @Test
    void leeresSemesterWirdGespeichert() {

        Benutzerkonto benutzerin = erstelleTestBenutzerin();

        Long benutzerId = benutzerin.getId();

        semesterRepository.save(
            new SemesterplanSemester(benutzerin, 1)
        );

        // Änderungen in die Datenbank schreiben.
        entityManager.flush();

        // Gespeicherte Objekte erneut aus der Datenbank laden.
        entityManager.clear();

        var semester = semesterRepository
            .findByBenutzer_IdOrderBySemesterNrAsc(benutzerId);

        assertEquals(1, semester.size());
        assertEquals(1, semester.getFirst().getSemesterNr());

        // Ein Semester ist vorhanden, obwohl kein Modul geplant wurde.
        assertEquals(
            1L,
            eintragRepository.countPlannedSemesters(benutzerId)
        );

        assertEquals(
            0L,
            eintragRepository.countByBenutzerId(benutzerId)
        );
    }

    @Test
    void semesterWerdenOhneDoppelzaehlungBeruecksichtigt() {

        Benutzerkonto benutzerin = erstelleTestBenutzerin();

        // Vorhandene Module der eigenen Studienordnung verwenden.
        List<Modul> module = modulRepository
            .findByStudienordnungId(
                benutzerin.getStudienordnung().getId()
            );

        semesterRepository.save(
            new SemesterplanSemester(benutzerin, 1)
        );

        semesterRepository.save(
            new SemesterplanSemester(benutzerin, 2)
        );

        // Modulzuordnung zum ersten Semester.
        eintragRepository.save(
            new SemesterplanEintrag(
                benutzerin,
                module.get(0),
                1
            )
        );

        // Simuliert eine bereits bestehende Semesterzuordnung.
        eintragRepository.save(
            new SemesterplanEintrag(
                benutzerin,
                module.get(1),
                3
            )
        );

        entityManager.flush();
        entityManager.clear();

        assertEquals(
            List.of(1, 2, 3),
            eintragRepository.findPlannedSemesterNumbers(
                benutzerin.getId()
            )
        );

        assertEquals(
            3L,
            eintragRepository.countPlannedSemesters(
                benutzerin.getId()
            )
        );
    }

    @Test
    void semesterWerdenBenutzerbezogenGeladen() {

        Benutzerkonto erste = erstelleTestBenutzerin();
        Benutzerkonto zweite = erstelleTestBenutzerin();

        semesterRepository.save(
            new SemesterplanSemester(erste, 1)
        );

        semesterRepository.save(
            new SemesterplanSemester(zweite, 2)
        );

        entityManager.flush();
        entityManager.clear();

        var semesterErste = semesterRepository
            .findByBenutzer_IdOrderBySemesterNrAsc(erste.getId());

        assertEquals(1, semesterErste.size());
        assertEquals(1, semesterErste.getFirst().getSemesterNr());

        assertEquals(
            List.of(2),
            eintragRepository.findPlannedSemesterNumbers(
                zweite.getId()
            )
        );
    }

    @Test
    void ModuleWerdenNachGespeicherterPositionGeladen() {

        Benutzerkonto benutzerin = erstelleTestBenutzerin();

        List<Modul> module = modulRepository
        .findByStudienordnungId(
            benutzerin.getStudienordnung().getId()
        );

        Modul erstesModul = module.get(0);
        Modul zweitesModul = module.get(1);
        Modul altesModul = module.get(2);

        eintragRepository.save(
            new SemesterplanEintrag(
                benutzerin, erstesModul, 1, 1
            )
        );

        eintragRepository.save(
            new SemesterplanEintrag(
                benutzerin, zweitesModul, 1, 0
            )
        );

        // Simuliert einen älteren Eintrag ohne Position.
        eintragRepository.save(
            new SemesterplanEintrag(
                benutzerin, altesModul, 1
            )
        );

        entityManager.flush();
        entityManager.clear();

        List<Long> modulIds = eintragRepository
        .findAllForUser(benutzerin.getId())
        .stream()
        .map(eintrag -> eintrag.getModul().getId())
        .toList();

        assertEquals(
            List.of(
                zweitesModul.getId(),
                erstesModul.getId(),
                altesModul.getId()
            ),
            modulIds
        );
    }
}