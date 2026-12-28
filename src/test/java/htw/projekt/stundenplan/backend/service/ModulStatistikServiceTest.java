package htw.projekt.stundenplan.backend.service;
import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import htw.projekt.stundenplan.backend.dto.ModulStatistikDTO;
import htw.projekt.stundenplan.backend.entity.Fortschritt;
import htw.projekt.stundenplan.backend.entity.Modul;
import htw.projekt.stundenplan.backend.enums.FortschrittStatus;
import htw.projekt.stundenplan.backend.enums.Rolle;
import htw.projekt.stundenplan.backend.repository.FortschrittRepository;
import htw.projekt.stundenplan.backend.repository.ModulRepository;
import htw.projekt.stundenplan.backend.repository.StudienordnungRepository;

@ExtendWith(MockitoExtension.class)
class ModulStatistikServiceTest {

    @Mock
    private ModulRepository modulRepository;

    @Mock
    private FortschrittRepository fortschrittRepository;

    @Mock
    private StudienordnungRepository studienordnungRepository;

    private ModulStatistikService service;

    @BeforeEach
    void vorbereiten() {
        service = new ModulStatistikService(
                modulRepository,
                fortschrittRepository,
                studienordnungRepository
        );
    }

    @Test
    void beiEinerNoteWirdKeinDurchschnittAngezeigt() {

    //Testdaten vorbereiten
    Modul modul = mock(Modul.class);
    when(modul.getId()).thenReturn(1L);
    when(modul.getNummer()).thenReturn("B11");
    when(modul.getName()).thenReturn("Programmieren 1");
    when(modul.getSemester()).thenReturn(1);

    Fortschritt eintrag = mock(Fortschritt.class);
    when(eintrag.getModul()).thenReturn(modul);
    when(eintrag.getNote()).thenReturn(new BigDecimal("2.3"));

    when(studienordnungRepository.existsById(1L))
            .thenReturn(true);

    when(modulRepository.findByStudienordnungIdOrderBySemesterAscNummerAsc(1L))
            .thenReturn(List.of(modul));

    when(fortschrittRepository.findFuerModulstatistik(
            1L, Rolle.ROLE_STUDENT, FortschrittStatus.BESTANDEN))
            .thenReturn(List.of(eintrag));

    //Modulstatistik abrufen
    List<ModulStatistikDTO> ergebnis =
            service.getModulstatistik(1L, null);

     
    assertThat(ergebnis).hasSize(1);
    assertThat(ergebnis.get(0).anzahlBestanden()).isEqualTo(1);
    assertThat(ergebnis.get(0).durchschnittsnote()).isNull();
}

@Test
void durchschnittWirdAufEineNachkommastelleGerundet() {

    // Testdaten vorbereiten
    Modul modul = mock(Modul.class);
    when(modul.getId()).thenReturn(1L);
    when(modul.getSemester()).thenReturn(1);

    Fortschritt ersterEintrag = mock(Fortschritt.class);
    when(ersterEintrag.getModul()).thenReturn(modul);
    when(ersterEintrag.getNote()).thenReturn(new BigDecimal("2.3"));

    Fortschritt zweiterEintrag = mock(Fortschritt.class);
    when(zweiterEintrag.getModul()).thenReturn(modul);
    when(zweiterEintrag.getNote()).thenReturn(new BigDecimal("2.4"));

    when(studienordnungRepository.existsById(1L))
            .thenReturn(true);

    when(modulRepository.findByStudienordnungIdOrderBySemesterAscNummerAsc(1L))
            .thenReturn(List.of(modul));

    when(fortschrittRepository.findFuerModulstatistik(
            1L, Rolle.ROLE_STUDENT, FortschrittStatus.BESTANDEN))
            .thenReturn(List.of(ersterEintrag, zweiterEintrag));

    // Modulstatistik abrufen
    List<ModulStatistikDTO> ergebnis =
            service.getModulstatistik(1L, null);

    // Durchschnitt und Anzahl überprüfen
    assertThat(ergebnis).hasSize(1);
    assertThat(ergebnis.get(0).anzahlBestanden()).isEqualTo(2);
    assertThat(ergebnis.get(0).durchschnittsnote())
            .isEqualByComparingTo("2.4");
}
@Test
void nurModuleDesAusgewaehltenSemestersWerdenAngezeigt() {

    // Testdaten werden vorbereitet
    Modul erstesModul = mock(Modul.class);
    when(erstesModul.getSemester()).thenReturn(1);

    Modul zweitesModul = mock(Modul.class);
    when(zweitesModul.getSemester()).thenReturn(2);
    when(zweitesModul.getNummer()).thenReturn("B21");

    when(studienordnungRepository.existsById(1L))
            .thenReturn(true);

    when(modulRepository.findByStudienordnungIdOrderBySemesterAscNummerAsc(1L))
            .thenReturn(List.of(erstesModul, zweitesModul));

    when(fortschrittRepository.findFuerModulstatistik(
            1L, Rolle.ROLE_STUDENT, FortschrittStatus.BESTANDEN))
            .thenReturn(List.of());

    // Nur das zweite Semester awird ausgewählt
    List<ModulStatistikDTO> ergebnis =
            service.getModulstatistik(1L, 2);

    // Prüft ob nur das zweite Semester angezeigt wird
    assertThat(ergebnis).hasSize(1);
    assertThat(ergebnis.get(0).semester()).isEqualTo(2);
    assertThat(ergebnis.get(0).nummer()).isEqualTo("B21");
}


}