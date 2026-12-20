package htw.projekt.stundenplan.backend.service;

import htw.projekt.stundenplan.backend.entity.Benutzerkonto;
import htw.projekt.stundenplan.backend.entity.Fortschritt;
import htw.projekt.stundenplan.backend.entity.Modul;
import htw.projekt.stundenplan.backend.entity.Studienordnung;
import htw.projekt.stundenplan.backend.enums.FortschrittStatus;
import htw.projekt.stundenplan.backend.repository.ModulRepository;
import htw.projekt.stundenplan.backend.repository.FortschrittRepository;
import htw.projekt.stundenplan.backend.repository.SemesterplanEintragRepository;
import htw.projekt.stundenplan.backend.repository.SemesterplanSemesterRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SemesterplanServiceTest {

    private ModulRepository modulRepository;
    private FortschrittRepository fortschrittRepository;
    private SemesterplanEintragRepository semesterplanRepository;

    private SemesterplanService semesterplanService;

    // Erstellt die Repositories für jeden Test neu.
    @BeforeEach
    void setUp() {
        modulRepository = mock(ModulRepository.class);
        fortschrittRepository = mock(FortschrittRepository.class);
        semesterplanRepository = mock(SemesterplanEintragRepository.class);

        semesterplanService = new SemesterplanService(
                modulRepository,
                fortschrittRepository,
                semesterplanRepository,
                mock(DashboardService.class),
                mock(SemesterplanSemesterRepository.class)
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
}