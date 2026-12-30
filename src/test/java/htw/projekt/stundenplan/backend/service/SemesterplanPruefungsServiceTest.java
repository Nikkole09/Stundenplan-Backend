package htw.projekt.stundenplan.backend.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import htw.projekt.stundenplan.backend.dto.semesterplan.SemesterplanSaveRequest;
import htw.projekt.stundenplan.backend.dto.semesterplan.SemesterplanPlanungshinweis;
import htw.projekt.stundenplan.backend.dto.semesterplan.SemesterplanPruefungResponse;

import htw.projekt.stundenplan.backend.entity.Angebotssemester;
import htw.projekt.stundenplan.backend.entity.Benutzerkonto;
import htw.projekt.stundenplan.backend.entity.Fortschritt;
import htw.projekt.stundenplan.backend.entity.Modul;
import htw.projekt.stundenplan.backend.entity.ModulLpVoraussetzung;
import htw.projekt.stundenplan.backend.entity.ModulVoraussetzung;
import htw.projekt.stundenplan.backend.entity.Studienordnung;
import htw.projekt.stundenplan.backend.enums.FortschrittStatus;
import htw.projekt.stundenplan.backend.enums.VoraussetzungTyp;
import htw.projekt.stundenplan.backend.repository.ModulRepository;
import htw.projekt.stundenplan.backend.repository.FortschrittRepository;
import htw.projekt.stundenplan.backend.repository.ModulVoraussetzungRepository;
import htw.projekt.stundenplan.backend.repository.ModulLpVoraussetzungRepository;
import htw.projekt.stundenplan.backend.repository.SemesterplanEintragRepository;
import htw.projekt.stundenplan.backend.repository.SemesterplanSemesterRepository;

class SemesterplanPruefungsServiceTest {
    private ModulRepository modulRepository;
    private FortschrittRepository fortschrittRepository;
    private ModulVoraussetzungRepository voraussetzungRepository;
    private ModulLpVoraussetzungRepository lpRepository;

    private SemesterplanPruefungsService service;

    private Studienordnung ordnung;
    private Benutzerkonto benutzerin;

    @BeforeEach
    void setUp() {

        modulRepository = mock(ModulRepository.class);

        fortschrittRepository = mock(FortschrittRepository.class);

        voraussetzungRepository = mock(ModulVoraussetzungRepository.class);

        lpRepository = mock(ModulLpVoraussetzungRepository.class);

        BelegungsregelService belegungsregelService =
        new BelegungsregelService(
            voraussetzungRepository,
            fortschrittRepository,
            lpRepository
        );

        SemesterplanVoraussetzungsService voraussetzungsService =
        new SemesterplanVoraussetzungsService(
            modulRepository,
            fortschrittRepository,
            belegungsregelService
        );

        service = new SemesterplanPruefungsService(
            voraussetzungsService
        );

        ordnung = mock(Studienordnung.class);

        when(ordnung.getId()).thenReturn(1L);

        when(ordnung.getKennung()).thenReturn("08/24");

        benutzerin = mock(Benutzerkonto.class);

        when(benutzerin.getId()).thenReturn(1L);

        when(benutzerin.getStudienordnung()).thenReturn(ordnung);

        when(benutzerin.getStudienjahrgang()).thenReturn("WiSe 2024/25");

        when(fortschrittRepository.findAllForUser(1L)).thenReturn(List.of());

        when(voraussetzungRepository.findAllByStudienordnungId(1L)).thenReturn(List.of());

        when(lpRepository.findAllByStudienordnungId(1L)).thenReturn(List.of());
    }

    // Erstellt ein Testmodul.
    private Modul erstelleModul(
        Long id,
        String nummer,
        int fachsemester,
        Angebotssemester angebot
    ){

        Modul modul = mock(Modul.class);

        when(modul.getId()).thenReturn(id);
        when(modul.getNummer()).thenReturn(nummer);
        when(modul.getName()).thenReturn("Modul " + nummer);
        when(modul.getEcts()).thenReturn(6);
        when(modul.getSemester()).thenReturn(fachsemester);

        when(modul.getStudienordnung()).thenReturn(ordnung);

        when(modul.getAngebotssemester()).thenReturn(angebot);

        return modul;
    }

    // Erstellt ein persönliches Semester.
    private SemesterplanSaveRequest.SemesterEintrag semester(
        int semesterNr, Long... modulIds
    ){

        return new SemesterplanSaveRequest.SemesterEintrag(
            semesterNr,
            List.of(modulIds)
        );
    }

    // Erstellt einen zu prüfenden Semesterplan.
    private SemesterplanSaveRequest plan(
        SemesterplanSaveRequest.SemesterEintrag... semester
    ){
        return new SemesterplanSaveRequest(
            List.of(semester)
        );
    }

    @Test
    void wintersemesterModulImSommersemesterErzeugtHinweis() {

        Modul modul = erstelleModul(
            10L, "B11", 1,
            Angebotssemester.WINTERSEMESTER
        );

        when(modulRepository.findByStudienordnungId(1L))
        .thenReturn(List.of(modul));

        SemesterplanPruefungResponse ergebnis =
        service.pruefeSemesterplan(
            benutzerin,
            plan(semester(2, 10L))
        );

        assertTrue(ergebnis.hatKonflikte());

        assertEquals(1, ergebnis.anzahlKonflikte());

        SemesterplanPlanungshinweis hinweis = ergebnis.hinweise().getFirst();

        assertEquals(10L, hinweis.modulId());
        assertEquals(2, hinweis.semesterNr());
        assertEquals("ANGEBOTSSEMESTER", hinweis.typ());

        assertTrue(
            hinweis.begruendung().contains("Wintersemester")
        );

        assertTrue(
            hinweis.begruendung().contains("SoSe 2025")
        );
    }

    @Test
    void sommersemesterModulImWintersemesterErzeugtHinweis() {

        Modul modul = erstelleModul(
            10L, "B21", 2,
            Angebotssemester.SOMMERSEMESTER
        );

        when(modulRepository.findByStudienordnungId(1L))
        .thenReturn(List.of(modul));

        SemesterplanPruefungResponse ergebnis =
        service.pruefeSemesterplan(
            benutzerin,
            plan(semester(3, 10L))
        );

        assertEquals(1, ergebnis.anzahlKonflikte());

        assertTrue(
            ergebnis.hinweise().getFirst().begruendung().contains("Sommersemester")
        );

        assertTrue(
            ergebnis.hinweise().getFirst().begruendung().contains("WiSe 2025/26")
        );
    }

    @Test
    void passendeAngebotssemesterErzeugenKeineKonflikte() {

        Modul winter = erstelleModul(
            10L, "B11", 1,
            Angebotssemester.WINTERSEMESTER
        );

        Modul sommer = erstelleModul(
            20L, "B21", 2,
            Angebotssemester.SOMMERSEMESTER
        );

        when(modulRepository.findByStudienordnungId(1L))
        .thenReturn(List.of(winter, sommer));

        SemesterplanPruefungResponse ergebnis =
        service.pruefeSemesterplan(benutzerin,
            plan(
                semester(1, 10L),
                semester(2, 20L)
            )
        );

        assertTrue(ergebnis.hinweise().isEmpty());

        assertFalse(ergebnis.hatKonflikte());

        assertEquals(0, ergebnis.anzahlKonflikte());

        assertEquals(
            "Keine Planungskonflikte vorhanden",
            ergebnis.zusammenfassung()
        );
    }

    @Test
    void ganzjaehrigAngeboteneModuleSindInBeidenSemesternMoeglich() {

        Modul modul = erstelleModul(
            10L, "B11", 1,
            Angebotssemester.BEIDE
        );

        when(modulRepository.findByStudienordnungId(1L))
        .thenReturn(List.of(modul));

        assertFalse(
            service.pruefeSemesterplan(
                benutzerin,
                plan(semester(1, 10L))
            ).hatKonflikte()
        );

        assertFalse(
            service.pruefeSemesterplan(
                benutzerin,
                plan(semester(2, 10L))
            ).hatKonflikte()
        );
    }

    @Test
    void wintersemesterAngebotWirdAusUngerademFachsemesterErmittelt() {

        Modul modul = erstelleModul(
            10L, "B11", 1, null
        );

        when(modulRepository.findByStudienordnungId(1L))
        .thenReturn(List.of(modul));

        SemesterplanPruefungResponse ergebnis =
        service.pruefeSemesterplan(
            benutzerin,
            plan(semester(2, 10L))
        );

        assertEquals(1, ergebnis.anzahlKonflikte());

        assertEquals(
            "ANGEBOTSSEMESTER",
            ergebnis.hinweise().getFirst().typ()
        );

        assertTrue(
            ergebnis.hinweise().getFirst()
            .begruendung().contains("Wintersemester")
        );
    }

    @Test
    void sommersemesterAngebotWirdAusGerademFachsemesterErmittelt() {

        when(ordnung.getKennung())
        .thenReturn("17/14");

        Modul modul = erstelleModul(
            10L, "B21", 2, null
        );

        when(modulRepository.findByStudienordnungId(1L))
        .thenReturn(List.of(modul));

        SemesterplanPruefungResponse ergebnis =
        service.pruefeSemesterplan(
            benutzerin,
            plan(semester(3, 10L))
        );

        assertEquals(1, ergebnis.anzahlKonflikte());

        assertTrue(
            ergebnis.hinweise().getFirst()
            .begruendung().contains("Sommersemester")
        );
    }

    @Test
    void hinterlegtesAngebotssemesterHatVorrang() {

        Modul modul = erstelleModul(
            10L, "B11", 1,
            Angebotssemester.SOMMERSEMESTER
        );

        when(modulRepository.findByStudienordnungId(1L))
        .thenReturn(List.of(modul));

        // Hinterlegtes Sommersemester ist maßgeblich.
        assertFalse(
            service.pruefeSemesterplan(
                benutzerin,
                plan(semester(2, 10L))
            ).hatKonflikte()
        );

        assertTrue(
            service.pruefeSemesterplan(
                benutzerin,
                plan(semester(1, 10L))
            ).hatKonflikte()
        );
    }

    @ParameterizedTest
    @CsvSource({
        "08/24, WP1, 4",
        "08/24, B41, 4",
        "08/24, B16, 1",
        "08/24, B63, 6",
        "17/14, B55, 5",
        "17/14, B56, 5"
    })
    void flexibleModuleOhneAngebotErzeugenKeineFalschenKonflikte(
        String stupo,
        String nummer,
        int fachsemester
    ){

        when(ordnung.getKennung()).thenReturn(stupo);

        Modul modul = erstelleModul(
            10L, nummer, fachsemester, null
        );

        when(modulRepository.findByStudienordnungId(1L))
        .thenReturn(List.of(modul));

        int anderesSemester = fachsemester + 1;

        SemesterplanPruefungResponse ergebnis =
        service.pruefeSemesterplan(
            benutzerin,
            plan(semester(anderesSemester, 10L))
        );

        assertTrue(ergebnis.hinweise().isEmpty());

        assertFalse(ergebnis.hatKonflikte());
    }

    @Test
    void leererSemesterplanHatKeinePlanungskonflikte() {

        when(modulRepository.findByStudienordnungId(1L))
        .thenReturn(List.of());

        SemesterplanPruefungResponse ergebnis =
        service.pruefeSemesterplan(
            benutzerin,
            plan()
        );

        assertTrue(ergebnis.hinweise().isEmpty());

        assertEquals(0, ergebnis.anzahlKonflikte());

        assertFalse(ergebnis.hatKonflikte());

        assertEquals(
            "Keine Planungskonflikte vorhanden",
            ergebnis.zusammenfassung()
        );
    }

    @Test
    void angebotskonflikteWerdenNachPlanAenderungenAktualisiert() {

        Modul modul = erstelleModul(
            10L, "B11", 1,
            Angebotssemester.WINTERSEMESTER
        );

        when(modulRepository.findByStudienordnungId(1L))
        .thenReturn(List.of(modul));

        // Modul im passenden Semester hinzufügen.
        assertFalse(
            service.pruefeSemesterplan(
                benutzerin,
                plan(semester(1, 10L))
            ).hatKonflikte()
        );

        // Modul in ein unpassendes Semester verschieben.
        assertTrue(
            service.pruefeSemesterplan(
                benutzerin,
                plan(semester(2, 10L))
            ).hatKonflikte()
        );

        // Modul wieder entfernen.
        assertFalse(
            service.pruefeSemesterplan(
                benutzerin,
                plan(semester(2))
            ).hatKonflikte()
        );
    }

    @Test
    void bestandeneModuleErzeugenKeineNeuenAngebotskonflikte() {

        Modul modul = erstelleModul(
            10L, "B11", 1,
            Angebotssemester.WINTERSEMESTER
        );

        when(modulRepository.findByStudienordnungId(1L))
        .thenReturn(List.of(modul));

        Fortschritt fortschritt = new Fortschritt(benutzerin, modul);

        fortschritt.setStatus(
            FortschrittStatus.BESTANDEN
        );

        when(fortschrittRepository.findAllForUser(1L))
        .thenReturn(List.of(fortschritt));

        SemesterplanPruefungResponse ergebnis =
        service.pruefeSemesterplan(
            benutzerin,
            plan(semester(2, 10L))
        );

        assertTrue(ergebnis.hinweise().isEmpty());

        assertEquals(
            FortschrittStatus.BESTANDEN,
            fortschritt.getStatus()
        );
    }

    @Test
    void semesterplanKannTrotzPlanungskonfliktenGespeichertWerden() {

        Modul nv = erstelleModul(
            10L, "B11", 1,
            Angebotssemester.BEIDE
        );

        Modul ziel = erstelleModul(
            20L, "B31", 3,
            Angebotssemester.WINTERSEMESTER
        );

        when(modulRepository.findByStudienordnungId(1L))
        .thenReturn(List.of(nv, ziel));

        ModulVoraussetzung regel =
        new ModulVoraussetzung(ziel, nv, VoraussetzungTyp.NV);

        when(voraussetzungRepository.findAllByStudienordnungId(1L))
        .thenReturn(List.of(regel));

        SemesterplanSaveRequest request =
        plan(semester(2, 20L));

        // Der Plan enthält eine fehlende NV und ein falsches Angebot.
        SemesterplanPruefungResponse ergebnis =
        service.pruefeSemesterplan(benutzerin, request);

        assertTrue(ergebnis.hatKonflikte());

        assertEquals(2, ergebnis.anzahlKonflikte());

        SemesterplanEintragRepository semesterplanRepository =
        mock(SemesterplanEintragRepository.class);

        SemesterplanSemesterRepository semesterRepository =
        mock(SemesterplanSemesterRepository.class);

        DashboardService dashboardService = mock(DashboardService.class);

        SemesterplanService semesterplanService =
        new SemesterplanService(
            modulRepository,
            fortschrittRepository,
            semesterplanRepository,
            dashboardService,
            semesterRepository
        );

        when(modulRepository.findById(20L))
        .thenReturn(Optional.of(ziel));

        when(semesterplanRepository.findAllForUser(1L))
        .thenReturn(List.of());

        when(semesterRepository
        .findByBenutzer_IdOrderBySemesterNrAsc(1L))
        .thenReturn(List.of());

        // Der Semesterplan darf trotzdem gespeichert werden.
        assertDoesNotThrow(
            () -> semesterplanService.speichereSemesterplan(
                benutzerin,
                request
            )
        );

        verify(semesterplanRepository).save(
            argThat(eintrag ->
                eintrag.getModul().getId().equals(20L)
                && eintrag.getSemesterNr().equals(2)
            )
        );

        verify(fortschrittRepository, never()).save(any());

        verify(fortschrittRepository, never()).delete(any());
    }

    @Test
    void allePlanungskonflikteWerdenZusammengefuehrt() {

        Modul nv = erstelleModul(
            10L, "B11", 1,
            Angebotssemester.BEIDE
        );

        Modul ev = erstelleModul(
            20L, "B12", 1,
            Angebotssemester.BEIDE
        );

        Modul ziel = erstelleModul(
            30L, "B31", 3,
            Angebotssemester.WINTERSEMESTER
        );

        when(modulRepository.findByStudienordnungId(1L))
        .thenReturn(List.of(nv, ev, ziel));

        ModulVoraussetzung nvRegel = new ModulVoraussetzung(
            ziel, nv, VoraussetzungTyp.NV
        );

        ModulVoraussetzung evRegel = new ModulVoraussetzung(
            ziel, ev, VoraussetzungTyp.EV
        );

        when(voraussetzungRepository.findAllByStudienordnungId(1L))
        .thenReturn(List.of(nvRegel, evRegel));

        ModulLpVoraussetzung lpRegel =
        new ModulLpVoraussetzung(ziel, 60, null);

        when(lpRepository.findAllByStudienordnungId(1L))
        .thenReturn(List.of(lpRegel));

        SemesterplanPruefungResponse ergebnis =
        service.pruefeSemesterplan(
            benutzerin,
            plan(semester(2, 30L))
        );

        assertTrue(ergebnis.hatKonflikte());

        assertEquals(4, ergebnis.anzahlKonflikte());

        assertEquals(
            Set.of("NV", "EV", "LP", "ANGEBOTSSEMESTER"),
            Set.copyOf(
                ergebnis.hinweise().stream()
                .map(SemesterplanPlanungshinweis::typ)
                .toList()
            )
        );

        assertEquals(
            "4 Planungskonflikte vorhanden",
            ergebnis.zusammenfassung()
        );

        assertTrue(
            ergebnis.hinweise().stream()
            .allMatch(h -> h.modulId().equals(30L))
        );
    }
}