package htw.projekt.stundenplan.backend.service;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import htw.projekt.stundenplan.backend.dto.BenutzerkontoResponse;
import htw.projekt.stundenplan.backend.enums.Rolle;
import htw.projekt.stundenplan.backend.repository.BenutzerkontoRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Funktion:
 * Testet das Abrufen bestehender Professoren-
 * und Studierendenkonten.
 *
 * @author Nicole Eisner
 */
class BenutzerkontoServiceImplTest {

    private BenutzerkontoRepository benutzerkontoRepository;
    private BenutzerkontoServiceImpl benutzerkontoService;

    // 1. Testumgebung vorbereiten
    @BeforeEach
    void setUp() {
        benutzerkontoRepository = mock(BenutzerkontoRepository.class);
        benutzerkontoService =
                new BenutzerkontoServiceImpl(benutzerkontoRepository);
    }

    // 2. Professoren- und Studierendenkonten abrufen
    @Test
    void sollteProfessorenUndStudierendeZurueckgeben() {

        BenutzerkontoResponse professor = new BenutzerkontoResponse(
                1L,
                "Test Professor",
                "professor@htw-berlin.de",
                Rolle.ROLE_PROF
        );

        BenutzerkontoResponse student = new BenutzerkontoResponse(
                2L,
                "Test Studentin",
                "studentin@student.htw-berlin.de",
                Rolle.ROLE_STUDENT
        );

        when(benutzerkontoRepository.findKontenByRollen(
                List.of(Rolle.ROLE_PROF, Rolle.ROLE_STUDENT)))
                .thenReturn(List.of(professor, student));

        List<BenutzerkontoResponse> ergebnis =
                benutzerkontoService.getBenutzerkonten();

        assertEquals(2, ergebnis.size());

        assertEquals(1L, ergebnis.get(0).getId());
        assertEquals("Test Professor", ergebnis.get(0).getName());
        assertEquals("professor@htw-berlin.de", ergebnis.get(0).getEmail());
        assertEquals(Rolle.ROLE_PROF, ergebnis.get(0).getRolle());

        assertEquals(2L, ergebnis.get(1).getId());
        assertEquals("Test Studentin", ergebnis.get(1).getName());
        assertEquals("studentin@student.htw-berlin.de", ergebnis.get(1).getEmail());
        assertEquals(Rolle.ROLE_STUDENT, ergebnis.get(1).getRolle());
    }

    // 3. Nur die vorgesehenen Benutzerrollen abfragen
    @Test
    void sollteKeineAdminKontenAbfragen() {

        benutzerkontoService.getBenutzerkonten();

        verify(benutzerkontoRepository).findKontenByRollen(
                List.of(Rolle.ROLE_PROF, Rolle.ROLE_STUDENT)
        );

        verifyNoMoreInteractions(benutzerkontoRepository);
    }

    // 4. Leere Kontenliste korrekt zurückgeben
    @Test
    void sollteLeereListeZurueckgeben() {

        when(benutzerkontoRepository.findKontenByRollen(
                List.of(Rolle.ROLE_PROF, Rolle.ROLE_STUDENT)))
                .thenReturn(List.of());

        List<BenutzerkontoResponse> ergebnis =
                benutzerkontoService.getBenutzerkonten();

        assertNotNull(ergebnis);
        assertTrue(ergebnis.isEmpty());
    }
}