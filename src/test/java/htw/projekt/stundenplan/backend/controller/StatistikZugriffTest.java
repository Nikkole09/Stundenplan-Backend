package htw.projekt.stundenplan.backend.controller;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import htw.projekt.stundenplan.backend.config.SecurityConfig;
import htw.projekt.stundenplan.backend.dto.StatistikDTO;
import htw.projekt.stundenplan.backend.entity.Benutzerkonto;
import htw.projekt.stundenplan.backend.enums.Rolle;
import htw.projekt.stundenplan.backend.repository.BenutzerkontoRepository;
import htw.projekt.stundenplan.backend.security.JwtAuthenticationFilter;
import htw.projekt.stundenplan.backend.security.JwtTokenProvider;
import htw.projekt.stundenplan.backend.service.ModulStatistikService;
import htw.projekt.stundenplan.backend.service.StatistikPdfService;
import htw.projekt.stundenplan.backend.service.StatistikService;

/**
 * Testet, wer die Statistik aufrufen darf.
 *
 * @author Danusika Kirupakaran
 */
@WebMvcTest(StatistikController.class)
@ContextConfiguration(classes = {
    StatistikController.class,
    SecurityConfig.class,
    JwtAuthenticationFilter.class
})
class StatistikZugriffTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StatistikService statistikService;

    @MockitoBean
    private ModulStatistikService modulStatistikService;

    @MockitoBean
    private StatistikPdfService statistikPdfService;

    @MockitoBean
    private JwtTokenProvider tokenProvider;

    @MockitoBean
    private BenutzerkontoRepository benutzerkontoRepository;

    @Test
    void ohneAnmeldungKommt401() throws Exception {
        mockMvc.perform(get("/api/statistik")
                .param("kohorte", "WiSe20"))
                .andExpect(status().isUnauthorized());

        // Ohne Anmeldung darf die Statistik nicht berechnet werden.
        verifyNoInteractions(statistikService);
    }
    // Prüft den Zugriff für jede Benutzerrolle.

    @ParameterizedTest
    @EnumSource(Rolle.class)
    void nurProfessorinnenDuerfenStatistikSehen(Rolle rolle) throws Exception {

        when(tokenProvider.validateToken("test-token")).thenReturn(true);
        when(tokenProvider.getEmailFromToken("test-token"))
                .thenReturn("test@example.invalid");

        Benutzerkonto konto = org.mockito.Mockito.mock(Benutzerkonto.class);
        when(konto.getAktiv()).thenReturn(true);
        when(konto.getRolle()).thenReturn(rolle);
        when(benutzerkontoRepository.findByEmailIgnoreCase("test@example.invalid"))
                .thenReturn(Optional.of(konto));

        if (rolle == Rolle.ROLE_PROF) {
            // Die Professoren erhalten eine Statistik.
            when(statistikService.getStatistik("WiSe20"))
                    .thenReturn(new StatistikDTO("WiSe20", 58.0, List.of()));

            mockMvc.perform(get("/api/statistik")
                    .param("kohorte", "WiSe20")
                    .header("Authorization", "Bearer test-token"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.kohorte").value("WiSe20"))
                    .andExpect(jsonPath("$.durchschnittFortschritt").value(58.0));

            verify(statistikService).getStatistik("WiSe20");
        } else {
            // Andere Rollen erhalten keinen Zugriff.
            mockMvc.perform(get("/api/statistik")
                    .param("kohorte", "WiSe20")
                    .header("Authorization", "Bearer test-token"))
                    .andExpect(status().isForbidden());

            verifyNoInteractions(statistikService);
        }
    }
}
