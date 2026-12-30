package htw.projekt.stundenplan.backend.controller;

import htw.projekt.stundenplan.backend.config.SecurityConfig;
import htw.projekt.stundenplan.backend.dto.dashboard.DashboardModule;
import htw.projekt.stundenplan.backend.dto.dashboard.DashboardUser;
import htw.projekt.stundenplan.backend.dto.semesterplan.SemesterplanPlanungshinweis;
import htw.projekt.stundenplan.backend.dto.semesterplan.SemesterplanPruefungResponse;
import htw.projekt.stundenplan.backend.dto.semesterplan.SemesterplanResponse;
import htw.projekt.stundenplan.backend.dto.semesterplan.SemesterplanSaveRequest;
import htw.projekt.stundenplan.backend.entity.Benutzerkonto;
import htw.projekt.stundenplan.backend.enums.Rolle;
import htw.projekt.stundenplan.backend.repository.BenutzerkontoRepository;
import htw.projekt.stundenplan.backend.security.JwtAuthenticationFilter;
import htw.projekt.stundenplan.backend.security.JwtTokenProvider;
import htw.projekt.stundenplan.backend.service.CurrentUserService;
import htw.projekt.stundenplan.backend.service.SemesterplanPruefungsService;
import htw.projekt.stundenplan.backend.service.SemesterplanService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(SemesterplanController.class)
@ContextConfiguration(classes = {
        SemesterplanController.class,
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        CurrentUserService.class
})
class SemesterplanControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SemesterplanService semesterplanService;

    @MockitoBean
    private JwtTokenProvider tokenProvider;

    @MockitoBean
    private BenutzerkontoRepository benutzerkontoRepository;

        @MockitoBean
        private SemesterplanPruefungsService semesterplanPruefungsService;

    // Simuliert ein angemeldetes Benutzerkonto mit einer bestimmten Rolle.
    private Benutzerkonto erstelleAnmeldung(Rolle rolle) {

        Benutzerkonto konto = mock(Benutzerkonto.class);

        when(konto.getId()).thenReturn(1L);
        when(konto.getAktiv()).thenReturn(true);
        when(konto.getRolle()).thenReturn(rolle);

        when(tokenProvider.validateToken("test-token"))
                .thenReturn(true);

        when(tokenProvider.getEmailFromToken("test-token"))
                .thenReturn("test@example.invalid");

        when(benutzerkontoRepository
                .findByEmailIgnoreCase("test@example.invalid"))
                .thenReturn(Optional.of(konto));

        when(benutzerkontoRepository
                .findByEmail("test@example.invalid"))
                .thenReturn(Optional.of(konto));

        return konto;
    }

    @Test
    void ohneAnmeldungKeinZugriff() throws Exception {

        mockMvc.perform(get("/api/semesterplan"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/semesterplan/verfuegbare-module"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(put("/api/semesterplan")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"semester":[]}
                            """))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(semesterplanService);
    }

    @ParameterizedTest
    @EnumSource(value = Rolle.class, names = {
            "ROLE_ADMIN", "ROLE_PROF"
    })
    void andereRollenHabenKeinenZugriff(Rolle rolle) throws Exception {

        erstelleAnmeldung(rolle);

        mockMvc.perform(get("/api/semesterplan")
                        .header("Authorization", "Bearer test-token"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/semesterplan/verfuegbare-module")
                        .header("Authorization", "Bearer test-token"))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/semesterplan")
                        .header("Authorization", "Bearer test-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"semester":[]}
                            """))
                .andExpect(status().isForbidden());

        verifyNoInteractions(semesterplanService);
    }

    @Test
    void StudentinKannEigenenSemesterplanLaden() throws Exception {

        Benutzerkonto konto = erstelleAnmeldung(Rolle.ROLE_STUDENT);

        SemesterplanResponse response = new SemesterplanResponse(
                new DashboardUser(
                        1L, "Teststudentin",
                        "test@example.invalid", null
                ),
                "08/24",
                "WiSe 2024/25",
                180,
                List.of()
        );

        when(semesterplanService.ladeSemesterplan(konto))
                .thenReturn(response);

        mockMvc.perform(get("/api/semesterplan")
                        .header("Authorization", "Bearer test-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.id").value(1))
                .andExpect(jsonPath("$.studienordnung").value("08/24"))
                .andExpect(jsonPath("$.totalEcts").value(180))
                .andExpect(jsonPath("$.semester").isArray());

        verify(semesterplanService).ladeSemesterplan(konto);
    }

    @Test
    void StudentinKannVerfuegbareModuleLaden() throws Exception {

        Benutzerkonto konto = erstelleAnmeldung(Rolle.ROLE_STUDENT);

        DashboardModule modul = new DashboardModule(
                10L, "B11", "Programmierung 1", 6, 1,
                "OFFEN", null, List.of(), List.of()
        );

        when(semesterplanService.ladeVerfuegbareModule(konto))
                .thenReturn(List.of(modul));

        mockMvc.perform(get("/api/semesterplan/verfuegbare-module")
                        .header("Authorization", "Bearer test-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].status").value("OFFEN"));

        verify(semesterplanService).ladeVerfuegbareModule(konto);
    }

    @Test
    void StudentinKannEigenenSemesterplanSpeichern() throws Exception {

        Benutzerkonto konto = erstelleAnmeldung(Rolle.ROLE_STUDENT);

        SemesterplanSaveRequest request = new SemesterplanSaveRequest(
                List.of(
                        new SemesterplanSaveRequest.SemesterEintrag(
                                1, List.of(10L)
                        )
                )
        );

        mockMvc.perform(put("/api/semesterplan")
                        .header("Authorization", "Bearer test-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {
                            "semester": [
                                {
                                "semesterNr": 1,
                                "modulIds": [10]
                                }
                            ]
                            }
                            """))
                .andExpect(status().isNoContent());

        verify(semesterplanService)
                .speichereSemesterplan(konto, request);
    }

    @Test
    void ungueltigeSemesterzahlWirdAbgelehnt() throws Exception {

        erstelleAnmeldung(Rolle.ROLE_STUDENT);

        mockMvc.perform(put("/api/semesterplan")
                        .header("Authorization", "Bearer test-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {
                            "semester": [
                                {
                                "semesterNr": 0,
                                "modulIds": []
                                }
                            ]
                            }
                            """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(semesterplanService);
    }

    @Test
    void ungueltigeModulzuordnungWirdAbgelehnt() throws Exception {

        Benutzerkonto konto = erstelleAnmeldung(Rolle.ROLE_STUDENT);

        doThrow(new IllegalArgumentException(
                "Das Modul gehört nicht zur eigenen Studienordnung."
        )).when(semesterplanService)
                .speichereSemesterplan(eq(konto), any());

        mockMvc.perform(put("/api/semesterplan")
                        .header("Authorization", "Bearer test-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {
                            "semester": [
                                {
                                "semesterNr": 1,
                                "modulIds": [99]
                                }
                            ]
                            }
                            """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "Das Modul gehört nicht zur eigenen Studienordnung."
                ));
    }

        @Test
        void studentinKannSemesterplanAufKonfliktePruefen()
        throws Exception {
                Benutzerkonto konto = erstelleAnmeldung(Rolle.ROLE_STUDENT);

                SemesterplanPlanungshinweis hinweis = new SemesterplanPlanungshinweis(
                        10L,
                        2,
                        "ANGEBOTSSEMESTER",
                        "Das Modul wird nur im Wintersemester angeboten.",
                        null,
                        null,
                        null
                );

                SemesterplanPruefungResponse response =
                new SemesterplanPruefungResponse(
                        List.of(hinweis),
                        1,
                        true,
                        "1 Planungskonflikt vorhanden"
                );

                SemesterplanSaveRequest request =
                new SemesterplanSaveRequest(
                        List.of(
                                new SemesterplanSaveRequest.SemesterEintrag(
                                        2, List.of(10L)
                                )
                        )
                );

                when(semesterplanPruefungsService.pruefeSemesterplan(konto, request))
                .thenReturn(response);

                mockMvc.perform(
                        post("/api/semesterplan/pruefen")
                        .header(
                                "Authorization",
                                "Bearer test-token"
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {
                                "semester": [
                                {
                                "semesterNr": 2,
                                "modulIds": [10]
                                }
                                ]
                                }
                        """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hatKonflikte").value(true))
                .andExpect(jsonPath("$.anzahlKonflikte").value(1))
                .andExpect(jsonPath("$.zusammenfassung").value("1 Planungskonflikt vorhanden"))
                .andExpect(jsonPath("$.hinweise[0].modulId").value(10))
                .andExpect(jsonPath("$.hinweise[0].semesterNr").value(2))
                .andExpect(jsonPath("$.hinweise[0].typ").value("ANGEBOTSSEMESTER"));

                verify(semesterplanPruefungsService)
                .pruefeSemesterplan(konto, request);

                verifyNoInteractions(semesterplanService);
        }

        @Test
        void planungspruefungOhneAnmeldungWirdAbgelehnt()
        throws Exception {
                mockMvc.perform(
                        post("/api/semesterplan/pruefen")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"semester":[]}
                        """)
                )
                .andExpect(status().isUnauthorized());

                verifyNoInteractions(semesterplanPruefungsService);
        }

        @ParameterizedTest
        @EnumSource(value = Rolle.class, names = {"ROLE_ADMIN", "ROLE_PROF"})
        void andereRollenDuerfenSemesterplanNichtPruefen(Rolle rolle)
        throws Exception {
                erstelleAnmeldung(rolle);

                mockMvc.perform(
                        post("/api/semesterplan/pruefen")
                        .header(
                                "Authorization",
                                "Bearer test-token"
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"semester":[]}
                        """)
                )
                .andExpect(status().isForbidden());

                verifyNoInteractions(semesterplanPruefungsService);
        }

        @Test
        void ungueltigeSemesterzahlBeiPlanungspruefungWirdAbgelehnt()
        throws Exception {
                erstelleAnmeldung(Rolle.ROLE_STUDENT);

                mockMvc.perform(
                        post("/api/semesterplan/pruefen")
                        .header(
                                "Authorization",
                                "Bearer test-token"
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                "semester": [
                                {
                                        "semesterNr": 0,
                                        "modulIds": []
                                 }
                                ]
                                }
                        """)
                )
                .andExpect(status().isBadRequest());

                verifyNoInteractions(semesterplanPruefungsService);
        }
}