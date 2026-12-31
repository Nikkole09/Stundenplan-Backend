package htw.projekt.stundenplan.backend.controller;

import htw.projekt.stundenplan.backend.config.SecurityConfig;
import htw.projekt.stundenplan.backend.entity.Benutzerkonto;
import htw.projekt.stundenplan.backend.enums.Rolle;
import htw.projekt.stundenplan.backend.repository.BenutzerkontoRepository;
import htw.projekt.stundenplan.backend.security.JwtAuthenticationFilter;
import htw.projekt.stundenplan.backend.security.JwtTokenProvider;
import htw.projekt.stundenplan.backend.service.CurrentUserService;
import htw.projekt.stundenplan.backend.service.DokumenteService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(DokumenteController.class)
@ContextConfiguration(classes = {
        DokumenteController.class,
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        CurrentUserService.class
})
class DokumenteControllerTest {

    // MockMvc schickt Fake-Anfragen an den Controller,
    // wie ein Browser, aber ohne echten Server.
    @Autowired
    private MockMvc mockMvc;

    // Fake-DokumenteService, damit der Test keine echte PDF bauen muss.
    @MockitoBean
    private DokumenteService dokumenteService;

    // Fake fuer die Token-Pruefung bei der Anmeldung.
    @MockitoBean
    private JwtTokenProvider tokenProvider;

    // Fake-Datenbank fuer Benutzerkonten.
    @MockitoBean
    private BenutzerkontoRepository benutzerkontoRepository;

    // Simuliert eine Anmeldung mit der Rolle, die man uebergibt.
    // Heisst: Der Token "test-token" ist gueltig und gehoert
    // zu einem Konto mit dieser Rolle.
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

    // Test 1: Ohne Anmeldung, also ohne Token.
    // Beide Downloads muessen 401 geben (nicht angemeldet)
    // und der Service darf gar nicht aufgerufen werden.
    @Test
    void ohneAnmeldungKeinZugriff() throws Exception {

        mockMvc.perform(get("/api/dokumente/studienfortschritt"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/dokumente/semesterplan"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(dokumenteService);
    }

    // Test 2: Angemeldet, aber falsche Rolle.
    // Laeuft 2-mal, einmal als Admin und einmal als Prof.
    // Beide Downloads muessen 403 geben (verboten),
    // weil Dokumente nur fuer Studenten sind.
    @ParameterizedTest
    @EnumSource(value = Rolle.class, names = {
            "ROLE_ADMIN", "ROLE_PROF"
    })
    void andereRollenHabenKeinenZugriff(Rolle rolle) throws Exception {

        erstelleAnmeldung(rolle);

        mockMvc.perform(get("/api/dokumente/studienfortschritt")
                        .header("Authorization", "Bearer test-token"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/dokumente/semesterplan")
                        .header("Authorization", "Bearer test-token"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(dokumenteService);
    }

    // Test 3: Studentin laedt den Studienfortschritt herunter.
    // Der Fake-Service gibt eine kleine Fake-PDF zurueck.
    // Geprueft wird: 200 OK, es ist eine PDF,
    // der Dateiname ist studienfortschritt.pdf
    // und der Inhalt ist genau die Fake-PDF.
    @Test
    void studentinKannStudienfortschrittHerunterladen() throws Exception {

        Benutzerkonto konto = erstelleAnmeldung(Rolle.ROLE_STUDENT);

        byte[] pdf = "%PDF-test".getBytes();
        when(dokumenteService.studienfortschrittPdf(konto))
                .thenReturn(pdf);

        mockMvc.perform(get("/api/dokumente/studienfortschritt")
                        .header("Authorization", "Bearer test-token"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PDF))
                .andExpect(header().string(
                        "Content-Disposition",
                        containsString("studienfortschritt.pdf")
                ))
                .andExpect(content().bytes(pdf));

        // Prueft noch: Der Controller hat den Service
        // mit genau diesem Konto aufgerufen.
        verify(dokumenteService).studienfortschrittPdf(konto);
    }

    // Test 4: Studentin laedt den Semesterplan herunter.
    // Gleich wie Test 3, nur andere Adresse
    // und Dateiname semesterplan.pdf.
    @Test
    void studentinKannSemesterplanHerunterladen() throws Exception {

        Benutzerkonto konto = erstelleAnmeldung(Rolle.ROLE_STUDENT);

        byte[] pdf = "%PDF-test".getBytes();
        when(dokumenteService.semesterplanPdf(konto))
                .thenReturn(pdf);

        mockMvc.perform(get("/api/dokumente/semesterplan")
                        .header("Authorization", "Bearer test-token"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PDF))
                .andExpect(header().string(
                        "Content-Disposition",
                        containsString("semesterplan.pdf")
                ))
                .andExpect(content().bytes(pdf));

        verify(dokumenteService).semesterplanPdf(konto);
    }
}