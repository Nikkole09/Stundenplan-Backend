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
import htw.projekt.stundenplan.backend.dto.ProfessorCreateResponse;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Funktion:
 * Testet das Abrufen bestehender Benutzerkonten
 * und die Erstellung neuer Professorenkonten im Admin-Bereich.
 *
 * @author Nicole Eisner
 */
class AdminControllerTest {

    private MockMvc mockMvc;
    private BenutzerkontoService benutzerkontoService;
    private ProfessorService professorService;

    // 1. Testumgebung vorbereiten
    @BeforeEach
    void setUp() {
        professorService = mock(ProfessorService.class);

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

        // 6. Gültige Hochschul-E-Mail-Adressen akzeptieren
    @ParameterizedTest
    @ValueSource(strings = {
            "professor@htw-berlin.de",
            "PROFESSOR@HTW-BERLIN.DE"
    })
    void sollteGueltigeProfessorenkontenErstellen(String email) throws Exception {

        when(professorService.createProfessor(any()))
                .thenReturn(new ProfessorCreateResponse(
                        1L, "TestPasswort123!"
                ));

        mockMvc.perform(post("/api/admin/professors")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "name": "Test Professor",
                            "email": "%s"
                        }
                        """.formatted(email)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.initialPassword").value("TestPasswort123!"))
                .andExpect(header().string("Cache-Control", "no-store"));

        verify(professorService).createProfessor(any());
    }

    // 7. Ungültige E-Mail-Adressen ablehnen
    @ParameterizedTest
    @ValueSource(strings = {
            "professor@student.htw-berlin.de",
            "professor@gmail.com",
            "professor@htw-berlin.de.com",
            "ungueltige-email",
            ""
    })
    void sollteUngueltigeEmailAdressenAblehnen(String email) throws Exception {

        mockMvc.perform(post("/api/admin/professors")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "name": "Test Professor",
                            "email": "%s"
                        }
                        """.formatted(email)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(professorService);
    }

    // 8. Kontoerstellung ohne Namen verhindern
    @Test
    void sollteLeerenNamenAblehnen() throws Exception {

        mockMvc.perform(post("/api/admin/professors")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "name": "",
                            "email": "professor@htw-berlin.de"
                        }
                        """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(professorService);
    }
}