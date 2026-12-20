package htw.projekt.stundenplan.backend.controller;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import htw.projekt.stundenplan.backend.dto.BenutzerkontoResponse;
import htw.projekt.stundenplan.backend.enums.Rolle;
import htw.projekt.stundenplan.backend.service.BenutzerkontoService;
import htw.projekt.stundenplan.backend.service.ProfessorService;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Funktion:
 * Testet die Schnittstelle zum Abrufen bestehender
 * Benutzerkonten im Admin-Bereich.
 *
 * @author Nicole Eisner
 */
class AdminControllerTest {

    private MockMvc mockMvc;
    private BenutzerkontoService benutzerkontoService;

    // 1. Testumgebung vorbereiten
    @BeforeEach
    void setUp() {
        ProfessorService professorService =
                mock(ProfessorService.class);

        benutzerkontoService =
                mock(BenutzerkontoService.class);

        AdminController adminController = new AdminController(
                professorService,
                benutzerkontoService
        );

        mockMvc = MockMvcBuilders
                .standaloneSetup(adminController)
                .build();
    }

    // 2. Kontenliste mit den richtigen Daten zurückgeben
    @Test
    void sollteBenutzerkontenZurueckgeben() throws Exception {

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

        when(benutzerkontoService.getBenutzerkonten())
                .thenReturn(List.of(professor, student));

        mockMvc.perform(get("/api/admin/accounts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))

                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Test Professor"))
                .andExpect(jsonPath("$[0].email").value("professor@htw-berlin.de"))
                .andExpect(jsonPath("$[0].rolle").value("ROLE_PROF"))

                .andExpect(jsonPath("$[1].id").value(2))
                .andExpect(jsonPath("$[1].name").value("Test Studentin"))
                .andExpect(jsonPath("$[1].email").value("studentin@student.htw-berlin.de"))
                .andExpect(jsonPath("$[1].rolle").value("ROLE_STUDENT"));

        verify(benutzerkontoService).getBenutzerkonten();
    }

    // 3. Nur die vier vorgesehenen Kontodaten zurückgeben
    @Test
    void sollteKeineSensiblenDatenZurueckgeben() throws Exception {

        BenutzerkontoResponse konto = new BenutzerkontoResponse(
                1L,
                "Test Professor",
                "professor@htw-berlin.de",
                Rolle.ROLE_PROF
        );

        when(benutzerkontoService.getBenutzerkonten())
                .thenReturn(List.of(konto));

        mockMvc.perform(get("/api/admin/accounts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].length()").value(4))
                .andExpect(jsonPath("$[0].id").exists())
                .andExpect(jsonPath("$[0].name").exists())
                .andExpect(jsonPath("$[0].email").exists())
                .andExpect(jsonPath("$[0].rolle").exists())
                .andExpect(jsonPath("$[0].passwordHash").doesNotExist())
                .andExpect(jsonPath("$[0].password").doesNotExist())
                .andExpect(jsonPath("$[0].initialPassword").doesNotExist())
                .andExpect(jsonPath("$[0].bestaetigungsToken").doesNotExist());
    }

    // 4. Leere Kontenliste korrekt zurückgeben
    @Test
    void sollteLeereKontenlisteZurueckgeben() throws Exception {

        when(benutzerkontoService.getBenutzerkonten())
                .thenReturn(List.of());

        mockMvc.perform(get("/api/admin/accounts"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    // 5. Zwischenspeichern der Kontendaten verhindern
    @Test
    void sollteKontendatenNichtCachen() throws Exception {

        when(benutzerkontoService.getBenutzerkonten())
                .thenReturn(List.of());

        mockMvc.perform(get("/api/admin/accounts"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"));
    }
}