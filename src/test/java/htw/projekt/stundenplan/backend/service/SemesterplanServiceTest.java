package htw.projekt.stundenplan.backend.service;

import htw.projekt.stundenplan.backend.entity.Benutzerkonto;
import htw.projekt.stundenplan.backend.entity.Fortschritt;
import htw.projekt.stundenplan.backend.entity.Modul;
import htw.projekt.stundenplan.backend.entity.Studienordnung;
import htw.projekt.stundenplan.backend.entity.SemesterplanEintrag;
import htw.projekt.stundenplan.backend.entity.SemesterplanSemester;
import htw.projekt.stundenplan.backend.enums.FortschrittStatus;
import htw.projekt.stundenplan.backend.repository.ModulRepository;
import htw.projekt.stundenplan.backend.repository.FortschrittRepository;
import htw.projekt.stundenplan.backend.repository.SemesterplanEintragRepository;
import htw.projekt.stundenplan.backend.repository.SemesterplanSemesterRepository;
import htw.projekt.stundenplan.backend.dto.dashboard.DashboardModule;
import htw.projekt.stundenplan.backend.dto.semesterplan.SemesterplanResponse;
import htw.projekt.stundenplan.backend.dto.semesterplan.SemesterplanSaveRequest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

class SemesterplanServiceTest {

    private ModulRepository modulRepository;
    private FortschrittRepository fortschrittRepository;
    private SemesterplanEintragRepository semesterplanRepository;
    private DashboardService dashboardService;
    private SemesterplanSemesterRepository semesterRepository;

    private SemesterplanService semesterplanService;

    // Erstellt die Repositories für jeden Test neu.
    @BeforeEach
    void setUp() {
        modulRepository = mock(ModulRepository.class);
        fortschrittRepository = mock(FortschrittRepository.class);
        semesterplanRepository = mock(SemesterplanEintragRepository.class);
        dashboardService = mock(DashboardService.class);
        semesterRepository = mock(SemesterplanSemesterRepository.class);

        semesterplanService = new SemesterplanService(
                modulRepository,
                fortschrittRepository,
                semesterplanRepository,
                dashboardService,
                semesterRepository
                
        );
    }

    // Erstellt eine simulierte Studienordnung.
    private Studienordnung erstelleStudienordnung(Long id) {
        Studienordnung ordnung = mock(Studienordnung.class);
        when(ordnung.getId()).thenReturn(id);
        return ordnung;
    }

    // Erstellt eine simulierte Studentin mit eigener Studienordnung.
    private Benutzerkonto erstelleBenutzerin(Studienordnung ordnung) {
        Benutzerkonto benutzerin = mock(Benutzerkonto.class);

        when(benutzerin.getId()).thenReturn(1L);
        when(benutzerin.getStudienordnung()).thenReturn(ordnung);

        return benutzerin;
    }

    // Erstellt ein simuliertes Modul.
    private Modul erstelleModul(Long id, Studienordnung ordnung) {
        Modul modul = mock(Modul.class);

        when(modul.getId()).thenReturn(id);
        when(modul.getStudienordnung()).thenReturn(ordnung);

        return modul;
    }

    // Erstellt einen bestandenen Modulfortschritt.
    private Fortschritt erstelleBestandenenFortschritt(Modul modul) {
        Fortschritt fortschritt = mock(Fortschritt.class);

        when(fortschritt.getModul()).thenReturn(modul);
        when(fortschritt.getStatus())
                .thenReturn(FortschrittStatus.BESTANDEN);

        return fortschritt;
    }

    // Prüft die Filterung der verfügbaren Module.
    private void pruefeModulfilterung(Long studienordnungId) {

        Studienordnung ordnung = erstelleStudienordnung(studienordnungId);
        Benutzerkonto benutzerin = erstelleBenutzerin(ordnung);

        Modul offen = erstelleModul(10L, ordnung);
        Modul bestanden = erstelleModul(20L, ordnung);
        Modul eingeplant = erstelleModul(30L, ordnung);

        when(modulRepository
                .findByStudienordnungIdOrderBySemesterAscNummerAsc(
                        studienordnungId
                ))
                .thenReturn(List.of(offen, bestanden, eingeplant));

        Fortschritt fortschritt = erstelleBestandenenFortschritt(bestanden);

        when(fortschrittRepository.findAllForUser(1L))
                .thenReturn(List.of(fortschritt));

        when(semesterplanRepository.findPlannedModuleIds(1L))
                .thenReturn(List.of(30L));

        List<Modul> ergebnis = semesterplanService
                .ermittleVerfuegbareModule(benutzerin);

        assertEquals(List.of(offen), ergebnis);

        verify(modulRepository)
                .findByStudienordnungIdOrderBySemesterAscNummerAsc(
                        studienordnungId
                );
    }

    @Test
    void verfuegbareModuleFuerStuPO2014Ermitteln() {
        pruefeModulfilterung(1L);
    }

    @Test
    void verfuegbareModuleFuerStuPO2024Ermitteln() {
        pruefeModulfilterung(2L);
    }

    @Test
    void gueltigesModulKannHinzugefuegtWerden() {

        Studienordnung ordnung = erstelleStudienordnung(1L);
        Benutzerkonto benutzerin = erstelleBenutzerin(ordnung);
        Modul modul = erstelleModul(10L, ordnung);

        when(modulRepository.findById(10L))
                .thenReturn(Optional.of(modul));

        when(semesterplanRepository
                .existsByBenutzer_IdAndModul_Id(1L, 10L))
                .thenReturn(false);

        when(fortschrittRepository.findAllForUser(1L))
                .thenReturn(List.of());

        Modul ergebnis = semesterplanService
                .pruefeModulzuordnung(benutzerin, 10L);

        assertEquals(modul, ergebnis);
    }

    @Test
    void bereitsEingeplantesModulWirdAbgelehnt() {

        Studienordnung ordnung = erstelleStudienordnung(1L);
        Benutzerkonto benutzerin = erstelleBenutzerin(ordnung);
        Modul modul = erstelleModul(10L, ordnung);

        when(modulRepository.findById(10L))
                .thenReturn(Optional.of(modul));

        when(semesterplanRepository
                .existsByBenutzer_IdAndModul_Id(1L, 10L))
                .thenReturn(true);

        assertThrows(IllegalArgumentException.class, () ->
                semesterplanService.pruefeModulzuordnung(benutzerin, 10L)
        );
    }

    @Test
    void bestandenesModulWirdAbgelehnt() {

        Studienordnung ordnung = erstelleStudienordnung(1L);
        Benutzerkonto benutzerin = erstelleBenutzerin(ordnung);
        Modul modul = erstelleModul(10L, ordnung);

        when(modulRepository.findById(10L))
                .thenReturn(Optional.of(modul));

        when(semesterplanRepository
                .existsByBenutzer_IdAndModul_Id(1L, 10L))
                .thenReturn(false);

        Fortschritt fortschritt = erstelleBestandenenFortschritt(modul);

        when(fortschrittRepository.findAllForUser(1L))
                .thenReturn(List.of(fortschritt));

        assertThrows(IllegalArgumentException.class, () ->
                semesterplanService.pruefeModulzuordnung(benutzerin, 10L)
        );
    }

    @Test
    void ModulAusAndererStudienordnungWirdAbgelehnt() {

        Studienordnung eigeneOrdnung = erstelleStudienordnung(1L);
        Studienordnung andereOrdnung = erstelleStudienordnung(2L);

        Benutzerkonto benutzerin = erstelleBenutzerin(eigeneOrdnung);
        Modul modul = erstelleModul(10L, andereOrdnung);

        when(modulRepository.findById(10L))
                .thenReturn(Optional.of(modul));

        assertThrows(IllegalArgumentException.class, () ->
                semesterplanService.pruefeModulzuordnung(benutzerin, 10L)
        );
    }

    @Test
    void nichtVorhandenesModulWirdAbgelehnt() {

        Studienordnung ordnung = erstelleStudienordnung(1L);
        Benutzerkonto benutzerin = erstelleBenutzerin(ordnung);

        when(modulRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () ->
                semesterplanService.pruefeModulzuordnung(benutzerin, 99L)
        );
    }

    @Test
    void fehlendeModulIdWirdAbgelehnt() {

        Studienordnung ordnung = erstelleStudienordnung(1L);
        Benutzerkonto benutzerin = erstelleBenutzerin(ordnung);

        assertThrows(IllegalArgumentException.class, () ->
                semesterplanService.pruefeModulzuordnung(benutzerin, null)
        );
    }

    @Test
    void fehlendeStudienordnungWirdAbgelehnt() {

        Benutzerkonto benutzerin = erstelleBenutzerin(null);

        assertThrows(IllegalArgumentException.class, () ->
                semesterplanService.ermittleVerfuegbareModule(benutzerin)
        );

        assertThrows(IllegalArgumentException.class, () ->
                semesterplanService.pruefeModulzuordnung(benutzerin, 10L)
        );
    }


    @Test
void semesterplanMitLeerenSemesternUndBestandenemModulLaden() {

    Studienordnung ordnung = erstelleStudienordnung(1L);
    Benutzerkonto benutzerin = erstelleBenutzerin(ordnung);
    Modul modul = erstelleModul(10L, ordnung);

    when(ordnung.getKennung()).thenReturn("08/24");
    when(ordnung.getGesamtEcts()).thenReturn(180);
    when(benutzerin.getStudienjahrgang()).thenReturn("WiSe 2024/25");

    SemesterplanEintrag eintrag =
            new SemesterplanEintrag(benutzerin, modul, 1);

    DashboardModule dashboardModul = new DashboardModule(
            10L, "B11", "Programmierung 1", 6, 1,
            "BESTANDEN", new BigDecimal("1.7"),
            List.of(), List.of()
    );

    when(semesterplanRepository.findPlannedSemesterNumbers(1L))
            .thenReturn(List.of(1, 2));

    when(semesterplanRepository.findAllForUser(1L))
            .thenReturn(List.of(eintrag));

    when(dashboardService.loadSemesterplanModules(benutzerin))
            .thenReturn(List.of(dashboardModul));

    SemesterplanResponse ergebnis =
            semesterplanService.ladeSemesterplan(benutzerin);

    assertEquals(2, ergebnis.semester().size());
    assertEquals("WiSe 2024/25", ergebnis.semester().get(0).zeitraum());
    assertEquals("BESTANDEN",
            ergebnis.semester().get(0).modules().getFirst().status());
    assertEquals(new BigDecimal("1.7"),
            ergebnis.semester().get(0).modules().getFirst().note());
    assertTrue(ergebnis.semester().get(1).modules().isEmpty());
}

@Test
void verfuegbareModuleImDtoFormatLaden() {

    Studienordnung ordnung = erstelleStudienordnung(1L);
    Benutzerkonto benutzerin = erstelleBenutzerin(ordnung);

    Modul offen = erstelleModul(10L, ordnung);
    Modul eingeplant = erstelleModul(20L, ordnung);

    DashboardModule dtoOffen = new DashboardModule(
            10L, "B11", "Programmierung 1", 6, 1,
            "OFFEN", null, List.of(), List.of()
    );

    DashboardModule dtoEingeplant = new DashboardModule(
            20L, "B15", "Mathematik", 5, 1,
            "OFFEN", null, List.of(), List.of()
    );

    when(modulRepository
            .findByStudienordnungIdOrderBySemesterAscNummerAsc(1L))
            .thenReturn(List.of(offen, eingeplant));

    when(fortschrittRepository.findAllForUser(1L))
            .thenReturn(List.of());

    when(semesterplanRepository.findPlannedModuleIds(1L))
            .thenReturn(List.of(20L));

    when(dashboardService.loadSemesterplanModules(benutzerin))
            .thenReturn(List.of(dtoOffen, dtoEingeplant));

    assertEquals(
            List.of(dtoOffen),
            semesterplanService.ladeVerfuegbareModule(benutzerin)
    );
}

@Test
void semesterplanMitModulUndLeeremSemesterSpeichern() {

    Studienordnung ordnung = erstelleStudienordnung(1L);
    Benutzerkonto benutzerin = erstelleBenutzerin(ordnung);
    Modul modul = erstelleModul(10L, ordnung);

    when(modulRepository.findById(10L))
            .thenReturn(Optional.of(modul));

    when(semesterplanRepository.findAllForUser(1L))
            .thenReturn(List.of());

    when(semesterRepository.findByBenutzer_IdOrderBySemesterNrAsc(1L))
            .thenReturn(List.of());

    when(fortschrittRepository.findAllForUser(1L))
            .thenReturn(List.of());

    SemesterplanSaveRequest request = new SemesterplanSaveRequest(
            List.of(
                    new SemesterplanSaveRequest.SemesterEintrag(
                            1, List.of(10L)
                    ),
                    new SemesterplanSaveRequest.SemesterEintrag(
                            2, List.of()
                    )
            )
    );

    semesterplanService.speichereSemesterplan(benutzerin, request);

    verify(semesterRepository).save(argThat(
            semester -> semester.getSemesterNr().equals(1)
    ));

    verify(semesterRepository).save(argThat(
            semester -> semester.getSemesterNr().equals(2)
    ));

    verify(semesterplanRepository).save(argThat(
            eintrag -> eintrag.getModul().getId().equals(10L)
                    && eintrag.getSemesterNr().equals(1)
    ));

    verify(fortschrittRepository, never()).save(any());
}

@Test
void bereitsEingeplantesBestandenesModulBleibtErhalten() {

    Studienordnung ordnung = erstelleStudienordnung(1L);
    Benutzerkonto benutzerin = erstelleBenutzerin(ordnung);
    Modul modul = erstelleModul(10L, ordnung);

    SemesterplanEintrag eintrag =
            new SemesterplanEintrag(benutzerin, modul, 1);

    SemesterplanSemester semester =
            new SemesterplanSemester(benutzerin, 1);

    Fortschritt fortschritt = erstelleBestandenenFortschritt(modul);

    when(fortschrittRepository.findAllForUser(1L))
            .thenReturn(List.of(fortschritt));

    when(semesterplanRepository.findAllForUser(1L))
            .thenReturn(List.of(eintrag));

    when(semesterRepository.findByBenutzer_IdOrderBySemesterNrAsc(1L))
            .thenReturn(List.of(semester));

    SemesterplanSaveRequest request = new SemesterplanSaveRequest(
            List.of(
                    new SemesterplanSaveRequest.SemesterEintrag(
                            1, List.of(10L)
                    )
            )
    );

    assertDoesNotThrow(() ->
            semesterplanService.speichereSemesterplan(benutzerin, request)
    );

    verify(semesterplanRepository, never()).delete(any());
    verify(semesterRepository, never()).delete(any());
    verify(fortschrittRepository, never()).save(any());
}

@Test
void doppelteSemesterzahlenWerdenAbgelehnt() {

    Studienordnung ordnung = erstelleStudienordnung(1L);
    Benutzerkonto benutzerin = erstelleBenutzerin(ordnung);

    when(semesterplanRepository.findAllForUser(1L))
            .thenReturn(List.of());

    SemesterplanSaveRequest request = new SemesterplanSaveRequest(
            List.of(
                    new SemesterplanSaveRequest.SemesterEintrag(
                            1, List.of()
                    ),
                    new SemesterplanSaveRequest.SemesterEintrag(
                            1, List.of()
                    )
            )
    );

    assertThrows(IllegalArgumentException.class, () ->
            semesterplanService.speichereSemesterplan(benutzerin, request)
    );

    verify(semesterRepository, never()).save(any());
    verify(semesterplanRepository, never()).save(any());
}

@Test
void doppelteModuleInVerschiedenenSemesternWerdenAbgelehnt() {

    Studienordnung ordnung = erstelleStudienordnung(1L);
    Benutzerkonto benutzerin = erstelleBenutzerin(ordnung);
    Modul modul = erstelleModul(10L, ordnung);

    SemesterplanEintrag eintrag =
            new SemesterplanEintrag(benutzerin, modul, 1);

    when(semesterplanRepository.findAllForUser(1L))
            .thenReturn(List.of(eintrag));

    SemesterplanSaveRequest request = new SemesterplanSaveRequest(
            List.of(
                    new SemesterplanSaveRequest.SemesterEintrag(
                            1, List.of(10L)
                    ),
                    new SemesterplanSaveRequest.SemesterEintrag(
                            2, List.of(10L)
                    )
            )
    );

    assertThrows(IllegalArgumentException.class, () ->
            semesterplanService.speichereSemesterplan(benutzerin, request)
    );

    verify(semesterRepository, never()).save(any());
    verify(semesterplanRepository, never()).save(any());
    verify(semesterplanRepository, never()).delete(any());
}
        @Test
        void neueModuleWerdenMitIhrerPositionGespeichert() {

                Studienordnung ordnung = erstelleStudienordnung(1L);
                Benutzerkonto benutzerin = erstelleBenutzerin(ordnung);

                Modul erstesModul = erstelleModul(10L, ordnung);
                Modul zweitesModul = erstelleModul(20L, ordnung);

                when(modulRepository.findById(10L))
                .thenReturn(Optional.of(erstesModul));

                when(modulRepository.findById(20L))
                .thenReturn(Optional.of(zweitesModul));

                when(semesterplanRepository.findAllForUser(1L))
                .thenReturn(List.of());

                when(semesterRepository
                .findByBenutzer_IdOrderBySemesterNrAsc(1L))
                .thenReturn(List.of());

                when(fortschrittRepository.findAllForUser(1L))
                .thenReturn(List.of());

                SemesterplanSaveRequest request = new SemesterplanSaveRequest(
                        List.of(
                                new SemesterplanSaveRequest.SemesterEintrag(
                                        1, List.of(20L, 10L)
                                )
                        )
                );

                semesterplanService.speichereSemesterplan(
                        benutzerin, request
                );

                verify(semesterplanRepository).save(argThat(
                        eintrag -> eintrag.getModul().getId().equals(20L)
                        && Integer.valueOf(0).equals(eintrag.getPosition())
                ));

                verify(semesterplanRepository).save(argThat(
                        eintrag -> eintrag.getModul().getId().equals(10L)
                        && Integer.valueOf(1).equals(eintrag.getPosition())
                ));
        }

        @Test
        void ModulreihenfolgeInnerhalbEinesSemestersAendern() {

                Studienordnung ordnung = erstelleStudienordnung(1L);
                Benutzerkonto benutzerin = erstelleBenutzerin(ordnung);

                Modul erstesModul = erstelleModul(10L, ordnung);
                Modul zweitesModul = erstelleModul(20L, ordnung);

                SemesterplanEintrag ersterEintrag =
                new SemesterplanEintrag(
                        benutzerin, erstesModul, 1, 0
                );

                SemesterplanEintrag zweiterEintrag =
                new SemesterplanEintrag(
                        benutzerin, zweitesModul, 1, 1
                );

                when(semesterplanRepository.findAllForUser(1L))
                .thenReturn(List.of(ersterEintrag, zweiterEintrag));

                when(semesterRepository
                .findByBenutzer_IdOrderBySemesterNrAsc(1L))
                .thenReturn(List.of(
                        new SemesterplanSemester(benutzerin, 1)
                ));

                SemesterplanSaveRequest request =
                new SemesterplanSaveRequest(
                        List.of(
                                new SemesterplanSaveRequest.SemesterEintrag(
                                        1, List.of(20L, 10L)
                                )
                        )
                );

                semesterplanService.speichereSemesterplan(
                        benutzerin, request
                );

                assertEquals(1, ersterEintrag.getPosition());
                assertEquals(0, zweiterEintrag.getPosition());

                assertEquals(1, ersterEintrag.getSemesterNr());
                assertEquals(1, zweiterEintrag.getSemesterNr());

                verify(semesterplanRepository).save(ersterEintrag);
                verify(semesterplanRepository).save(zweiterEintrag);
        }

        @Test
        void ModulKannInAnderesSemesterVerschobenWerden() {
                Studienordnung ordnung = erstelleStudienordnung(1L);
                Benutzerkonto benutzerin = erstelleBenutzerin(ordnung);

                Modul modul = erstelleModul(10L, ordnung);
                Modul weiteresModul = erstelleModul(20L, ordnung);

                SemesterplanEintrag eintrag =
                new SemesterplanEintrag(
                        benutzerin, modul, 3, 0
                );

                SemesterplanEintrag weitererEintrag =
                new SemesterplanEintrag(
                        benutzerin, weiteresModul, 4, 0
                );

                when(semesterplanRepository.findAllForUser(1L))
                .thenReturn(List.of(eintrag, weitererEintrag));

                when(semesterRepository
                .findByBenutzer_IdOrderBySemesterNrAsc(1L))
                .thenReturn(List.of(
                        new SemesterplanSemester(benutzerin, 3),
                        new SemesterplanSemester(benutzerin, 4)
                ));

                SemesterplanSaveRequest request =
                new SemesterplanSaveRequest(
                        List.of(
                                new SemesterplanSaveRequest.SemesterEintrag(
                                        3, List.of()
                                ),
                                new SemesterplanSaveRequest.SemesterEintrag(
                                        4, List.of(20L, 10L)
                                )
                        )
                );

                semesterplanService.speichereSemesterplan(
                        benutzerin, request
                );

                assertEquals(4, eintrag.getSemesterNr());
                assertEquals(1, eintrag.getPosition());

                verify(semesterplanRepository).save(eintrag);
                verify(semesterplanRepository, never()).delete(any());
                verify(semesterRepository, never()).delete(any());
        }

        @Test
        void EntferntesModulWirdAusSemesterplanGeloescht() {

                Studienordnung ordnung = erstelleStudienordnung(1L);
                Benutzerkonto benutzerin = erstelleBenutzerin(ordnung);

                Modul modul = erstelleModul(10L, ordnung);

                SemesterplanEintrag eintrag =
                new SemesterplanEintrag(
                        benutzerin, modul, 1, 0
                );

                SemesterplanSemester semester =
                new SemesterplanSemester(benutzerin, 1);

                when(semesterplanRepository.findAllForUser(1L))
                .thenReturn(List.of(eintrag));

                when(semesterRepository
                .findByBenutzer_IdOrderBySemesterNrAsc(1L))
                .thenReturn(List.of(semester));

                SemesterplanSaveRequest request =
                new SemesterplanSaveRequest(
                        List.of(
                                new SemesterplanSaveRequest.SemesterEintrag(
                                        1, List.of()
                                )
                        )
                );

                semesterplanService.speichereSemesterplan(
                        benutzerin, request
                );

                verify(semesterplanRepository).delete(eintrag);

                verify(semesterRepository, never()).delete(any());
        }

        @Test
        void EntferntesSemesterWirdMitSeinenModulzuordnungenGeloescht() {

                Studienordnung ordnung = erstelleStudienordnung(1L);
                Benutzerkonto benutzerin = erstelleBenutzerin(ordnung);

                Modul modul = erstelleModul(10L, ordnung);

                SemesterplanSemester erstesSemester =
                new SemesterplanSemester(benutzerin, 1);

                SemesterplanSemester zweitesSemester =
                new SemesterplanSemester(benutzerin, 2);

                SemesterplanEintrag eintrag =
                new SemesterplanEintrag(
                        benutzerin, modul, 2, 0
                );

                when(semesterplanRepository.findAllForUser(1L))
                .thenReturn(List.of(eintrag));

                when(semesterRepository
                .findByBenutzer_IdOrderBySemesterNrAsc(1L))
                .thenReturn(List.of(
                        erstesSemester, zweitesSemester
                ));

                SemesterplanSaveRequest request =
                new SemesterplanSaveRequest(
                        List.of(
                                new SemesterplanSaveRequest.SemesterEintrag(
                                        1, List.of()
                                )
                        )
                );

                semesterplanService.speichereSemesterplan(
                        benutzerin, request
                );

                verify(semesterplanRepository).delete(eintrag);
                verify(semesterRepository).delete(zweitesSemester);

                verify(semesterRepository, never())
                .delete(erstesSemester);
        }

        @Test
        void DoppelteModuleInnerhalbEinesSemestersWerdenAbgelehnt() {

                Studienordnung ordnung = erstelleStudienordnung(1L);
                Benutzerkonto benutzerin = erstelleBenutzerin(ordnung);

                Modul modul = erstelleModul(10L, ordnung);

                SemesterplanEintrag eintrag =
                new SemesterplanEintrag(
                        benutzerin, modul, 1, 0
                );

                when(semesterplanRepository.findAllForUser(1L))
                .thenReturn(List.of(eintrag));

                SemesterplanSaveRequest request =
                new SemesterplanSaveRequest(
                        List.of(
                                new SemesterplanSaveRequest.SemesterEintrag(
                                        1, List.of(10L, 10L)
                                )
                        )
                );

                assertThrows(
                        IllegalArgumentException.class,
                        () -> semesterplanService.speichereSemesterplan(
                                benutzerin, request
                        )
                );

                verify(semesterplanRepository, never()).save(any());
                verify(semesterplanRepository, never()).delete(any());
                verify(semesterRepository, never()).save(any());
                verify(semesterRepository, never()).delete(any());
        }

        @Test
        void PlanbearbeitungVeraendertKeineStudienleistungen() {

                Studienordnung ordnung = erstelleStudienordnung(1L);
                Benutzerkonto benutzerin = erstelleBenutzerin(ordnung);

                Modul bestandenesModul = erstelleModul(10L, ordnung);
                Modul neuesModul = erstelleModul(20L, ordnung);

                Fortschritt fortschritt =
                new Fortschritt(benutzerin, bestandenesModul);

                fortschritt.setStatus(FortschrittStatus.BESTANDEN);
                fortschritt.setNote(new BigDecimal("1.7"));

                SemesterplanEintrag eintrag =
                new SemesterplanEintrag(
                        benutzerin, bestandenesModul, 1, 0
                );

                when(semesterplanRepository.findAllForUser(1L))
                .thenReturn(List.of(eintrag));

                when(semesterRepository
                .findByBenutzer_IdOrderBySemesterNrAsc(1L))
                .thenReturn(List.of(
                        new SemesterplanSemester(benutzerin, 1)
                ));

                when(modulRepository.findById(20L))
                .thenReturn(Optional.of(neuesModul));

                when(fortschrittRepository.findAllForUser(1L))
                .thenReturn(List.of(fortschritt));

                SemesterplanSaveRequest request =
                new SemesterplanSaveRequest(
                        List.of(
                                new SemesterplanSaveRequest.SemesterEintrag(
                                        1, List.of(20L)
                                )
                        )
                );

                semesterplanService.speichereSemesterplan(
                        benutzerin, request
                );

                assertEquals(
                        FortschrittStatus.BESTANDEN,
                        fortschritt.getStatus()
                );

                assertEquals(
                        new BigDecimal("1.7"),
                        fortschritt.getNote()
                );

                verify(semesterplanRepository).delete(eintrag);

                verify(fortschrittRepository).findAllForUser(1L);

                verifyNoMoreInteractions(fortschrittRepository);
        }
}