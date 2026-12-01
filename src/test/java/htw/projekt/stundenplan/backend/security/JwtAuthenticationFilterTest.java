package htw.projekt.stundenplan.backend.security;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.verifyNoInteractions;
import htw.projekt.stundenplan.backend.entity.Benutzerkonto;
import htw.projekt.stundenplan.backend.enums.Rolle;
import htw.projekt.stundenplan.backend.repository.BenutzerkontoRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Testet die Rollenübernahme nach der Token-Prüfung.
 *
 * @author Danusika Kirupakaran
 */
class JwtAuthenticationFilterTest {

    @AfterEach
    void aufraeumen() {
        // Entfernt die Test-Anmeldung nach jedem Test.
        SecurityContextHolder.clearContext();
    }

    // Führt denselben Test für Studentin, Professorin und Admin aus.
    @ParameterizedTest
    @EnumSource(Rolle.class)
    void gespeicherteRolleWirdUebernommen(Rolle rolle) throws Exception {
        SecurityContextHolder.clearContext();

        JwtTokenProvider tokenProvider = mock(JwtTokenProvider.class);
        BenutzerkontoRepository repository =
                mock(BenutzerkontoRepository.class);

        JwtAuthenticationFilter filter =
                new JwtAuthenticationFilter(tokenProvider, repository);

        // Der Token ist für diesen Test gültig.
        when(tokenProvider.validateToken("test-token")).thenReturn(true);
        when(tokenProvider.getEmailFromToken("test-token"))
                .thenReturn("test@example.invalid");

        // Das Konto besitzt die gerade getestete Rolle.
        Benutzerkonto konto = mock(Benutzerkonto.class);
        when(konto.getAktiv()).thenReturn(true);
        when(konto.getRolle()).thenReturn(rolle);
        when(repository.findByEmailIgnoreCase("test@example.invalid"))
                .thenReturn(Optional.of(konto));

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer test-token");

        filter.doFilter(
                request,
                new MockHttpServletResponse(),
                new MockFilterChain());

        // Prüft, ob genau die gespeicherte Rolle übernommen wurde.
        var anmeldung = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(anmeldung);
        assertEquals(1, anmeldung.getAuthorities().size());
        assertEquals(
                rolle.name(),
                anmeldung.getAuthorities().iterator().next().getAuthority());
    }

    // Prüft fehlende und ungültige Token.
@ParameterizedTest
@ValueSource(strings = {"", "Bearer ungueltig"})
void ohneGueltigenTokenWirdNiemandAngemeldet(String header)
        throws Exception {

    SecurityContextHolder.clearContext();

    JwtTokenProvider tokenProvider = mock(JwtTokenProvider.class);
    BenutzerkontoRepository repository =
            mock(BenutzerkontoRepository.class);

    JwtAuthenticationFilter filter =
            new JwtAuthenticationFilter(tokenProvider, repository);

    when(tokenProvider.validateToken("ungueltig")).thenReturn(false);

    MockHttpServletRequest request = new MockHttpServletRequest();

    if (!header.isEmpty()) {
        request.addHeader("Authorization", header);
    }

    filter.doFilter(
            request,
            new MockHttpServletResponse(),
            new MockFilterChain());

    // Niemand darf angemeldet sein.
    assertNull(SecurityContextHolder.getContext().getAuthentication());

    // Ohne gültigen Token wird kein Benutzerkonto geladen.
    verifyNoInteractions(repository);
}
}