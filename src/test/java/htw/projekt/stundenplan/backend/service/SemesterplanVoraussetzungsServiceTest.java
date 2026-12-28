package htw.projekt.stundenplan.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import htw.projekt.stundenplan.backend.dto.semesterplan.SemesterplanSaveRequest;
import htw.projekt.stundenplan.backend.dto.semesterplan.SemesterplanVoraussetzungshinweis;
import htw.projekt.stundenplan.backend.entity.Benutzerkonto;
import htw.projekt.stundenplan.backend.entity.Fortschritt;
import htw.projekt.stundenplan.backend.entity.Modul;
import htw.projekt.stundenplan.backend.entity.ModulLpVoraussetzung;
import htw.projekt.stundenplan.backend.entity.ModulVoraussetzung;
import htw.projekt.stundenplan.backend.entity.Studienordnung;
import htw.projekt.stundenplan.backend.enums.FortschrittStatus;
import htw.projekt.stundenplan.backend.enums.VoraussetzungTyp;
import htw.projekt.stundenplan.backend.exception.BelegungsregelException;
import htw.projekt.stundenplan.backend.repository.FortschrittRepository;
import htw.projekt.stundenplan.backend.repository.ModulLpVoraussetzungRepository;
import htw.projekt.stundenplan.backend.repository.ModulRepository;
import htw.projekt.stundenplan.backend.repository.ModulVoraussetzungRepository;

public class SemesterplanVoraussetzungsServiceTest {
    private ModulRepository modulRepository;
    private FortschrittRepository fortschrittRepository;
    private ModulVoraussetzungRepository voraussetzungRepository;
    private ModulLpVoraussetzungRepository lpRepository;

    private BelegungsregelService belegungsregelService;
    private SemesterplanVoraussetzungsService service;

    private Studienordnung ordnung;
    private Benutzerkonto benutzerin;

    @BeforeEach
    void setUp(){
        modulRepository = mock(ModulRepository.class);
        fortschrittRepository = mock(FortschrittRepository.class);

        voraussetzungRepository = mock(ModulVoraussetzungRepository.class);

        lpRepository = mock(ModulLpVoraussetzungRepository.class);

        belegungsregelService = new BelegungsregelService(
            voraussetzungRepository,
            fortschrittRepository,
            lpRepository
        );

        service = new SemesterplanVoraussetzungsService(
            modulRepository,
            fortschrittRepository,
            belegungsregelService
        );

        ordnung = mock(Studienordnung.class);

        when(ordnung.getId()).thenReturn(1L);

        benutzerin = mock(Benutzerkonto.class);

        when(benutzerin.getId()).thenReturn(1L);

        when(benutzerin.getStudienordnung()).thenReturn(ordnung);

        when(fortschrittRepository.findAllForUser(1L)).thenReturn(List.of());

        when(voraussetzungRepository.findAllByStudienordnungId(1L)).thenReturn(List.of());

        when(lpRepository.findAllByStudienordnungId(1L)).thenReturn(List.of());
    }

    // Erstellt ein Testmodul.
    private Modul erstelleModul(Long id, String nummer, int semester, int lp) {
        Modul modul = mock(Modul.class);

        when(modul.getId()).thenReturn(id);
        when(modul.getNummer()).thenReturn(nummer);
        when(modul.getName()).thenReturn("Modul " + nummer);
        when(modul.getSemester()).thenReturn(semester);
        when(modul.getEcts()).thenReturn(lp);

        when(modul.getStudienordnung()).thenReturn(ordnung);

        return modul;
    }

    // Erstellt ein persönliches Semester.
    private SemesterplanSaveRequest.SemesterEintrag semester(int semesterNr, Long... modulIds) {
        return new SemesterplanSaveRequest.SemesterEintrag(
            semesterNr,
            List.of(modulIds)
        );
    }

    // Erstellt den zu prüfenden Semesterplan.
    private SemesterplanSaveRequest plan(SemesterplanSaveRequest.SemesterEintrag... semester) {
        return new SemesterplanSaveRequest(
            List.of(semester)
        );
    }

    @Test
    void frueherEingeplanteNvUndEvWerdenBeruecksichtigt() {
        Modul nv = erstelleModul(10L, "B11", 1, 6);
        Modul ev = erstelleModul(20L, "B12", 1, 5);
        Modul ziel = erstelleModul(30L, "B21", 2, 6);

        when(modulRepository.findByStudienordnungId(1L)).thenReturn(List.of(nv, ev, ziel));

        ModulVoraussetzung nvRegel = new ModulVoraussetzung(
            ziel, nv, VoraussetzungTyp.NV
        );

        ModulVoraussetzung evRegel = new ModulVoraussetzung(
            ziel, ev, VoraussetzungTyp.EV
        );

        when(voraussetzungRepository.findAllByStudienordnungId(1L))
        .thenReturn(List.of(nvRegel, evRegel));

        List<SemesterplanVoraussetzungshinweis> hinweise =
        service.ermittleHinweise(
            benutzerin,
            plan(
                semester(2, 30L),
                semester(1, 10L, 20L)
            )
        );

        assertTrue(hinweise.isEmpty());
    }

    @Test
    void gleicheUndSpaetereSemesterErfuellenKeineVoraussetzungen() {

        Modul nv = erstelleModul(10L, "B11", 1, 6);
        Modul ev = erstelleModul(20L, "B12", 1, 5);
        Modul ziel = erstelleModul(30L, "B21", 2, 6);

        when(modulRepository.findByStudienordnungId(1L)).thenReturn(List.of(nv, ev, ziel));

        ModulVoraussetzung nvRegel = new ModulVoraussetzung(
        ziel, nv, VoraussetzungTyp.NV);

        ModulVoraussetzung evRegel = new ModulVoraussetzung(
        ziel, ev, VoraussetzungTyp.EV);

        when(voraussetzungRepository.findAllByStudienordnungId(1L))
        .thenReturn(List.of(nvRegel, evRegel));

        List<SemesterplanVoraussetzungshinweis> hinweise = service.ermittleHinweise(
            benutzerin,
            plan(
                semester(1, 10L, 30L),
                semester(2, 20L)
            )
        );

        assertEquals(2, hinweise.size());

        assertEquals(List.of("NV", "EV"),
            hinweise.stream()
            .map(SemesterplanVoraussetzungshinweis::typ)
            .toList()
        );

        assertEquals(30L, hinweise.getFirst().modulId());
        assertEquals(1, hinweise.getFirst().semesterNr());
    }

    @Test
    void voraussetzungenWerdenNachPlanAenderungenNeuBewertet() {

        Modul nv = erstelleModul(10L, "B11", 1, 6);
        Modul ziel = erstelleModul(20L, "B21", 2, 6);

        when(modulRepository.findByStudienordnungId(1L))
        .thenReturn(List.of(nv, ziel));

        ModulVoraussetzung regel = new ModulVoraussetzung(ziel, nv, VoraussetzungTyp.NV);

        when(voraussetzungRepository.findAllByStudienordnungId(1L))
        .thenReturn(List.of(regel));

        // Voraussetzung wurde früher eingeplant.
        assertTrue(service.ermittleHinweise(
            benutzerin,
            plan(
                semester(1, 10L),
                semester(2, 20L)
            )
        ).isEmpty());

        // Voraussetzung wurde entfernt.
        assertEquals(1, service.ermittleHinweise(
            benutzerin,
            plan(semester(2, 20L))
        ).size());

        // Voraussetzung wurde wieder hinzugefügt.
        assertTrue(service.ermittleHinweise(
            benutzerin,
            plan(
                semester(1, 10L),
                semester(2, 20L)
            )
        ).isEmpty());
    }

    @Test
    void geplanteUndBestandeneLpWerdenOhneDoppelzaehlungBeruecksichtigt() {

        Modul bestanden = erstelleModul(10L, "B11", 2, 5);
        Modul frueher = erstelleModul(20L, "B21", 3, 6);
        Modul hoeheresSemester = erstelleModul(30L, "B41", 4, 9);
        Modul wpKatalog = erstelleModul(40L, "WP1", 1, 5);
        Modul ziel = erstelleModul(50L, "B42", 4, 8);
        Modul gleichesSemester = erstelleModul(60L, "B31", 3, 10);

        when(modulRepository.findByStudienordnungId(1L))
        .thenReturn(List.of(
            bestanden,
            frueher,
            hoeheresSemester,
            wpKatalog,
            ziel,
            gleichesSemester
        ));

        Fortschritt fortschritt = new Fortschritt(benutzerin, bestanden);

        fortschritt.setStatus(FortschrittStatus.BESTANDEN);

        when(fortschrittRepository.findAllForUser(1L)).thenReturn(List.of(fortschritt));

        ModulLpVoraussetzung gesamtLpRegel = new ModulLpVoraussetzung(ziel, 20, null);

        ModulLpVoraussetzung semesterLpRegel = new ModulLpVoraussetzung(ziel, 15, 3);

        when(lpRepository.findAllByStudienordnungId(1L))
        .thenReturn(List.of(gesamtLpRegel, semesterLpRegel));

        List<SemesterplanVoraussetzungshinweis> hinweise = service.ermittleHinweise(
            benutzerin,
            plan(
                semester(1, 10L, 20L, 30L, 40L),
                semester(2, 60L, 50L)
            )
        );

        assertEquals(1, hinweise.size());

        SemesterplanVoraussetzungshinweis hinweis = hinweise.getFirst();

        assertEquals("LP", hinweis.typ());
        assertEquals(50L, hinweis.modulId());
        assertEquals(15, hinweis.erforderlicheLp());
        assertEquals(11, hinweis.erreichteLp());
        assertEquals(4, hinweis.fehlendeLp());
    }

    @Test
    void tatsaechlichBestandeneModuleErfuellenVoraussetzungenAuchOhnePlanung() {
        Modul nv = erstelleModul(10L, "B11", 1, 6);
        Modul ziel = erstelleModul(20L, "B21", 2, 6);

        when(modulRepository.findByStudienordnungId(1L))
        .thenReturn(List.of(nv, ziel));

        Fortschritt fortschritt = new Fortschritt(benutzerin, nv);

        fortschritt.setStatus(FortschrittStatus.BESTANDEN);
        fortschritt.setNote(new BigDecimal("1.7"));

        when(fortschrittRepository.findAllForUser(1L))
        .thenReturn(List.of(fortschritt));

        ModulVoraussetzung regel = new ModulVoraussetzung(ziel, nv, VoraussetzungTyp.NV);

        when(voraussetzungRepository.findAllByStudienordnungId(1L))
        .thenReturn(List.of(regel));

        assertTrue(service.ermittleHinweise(
            benutzerin,
            plan(semester(2, 20L))
        ).isEmpty());

        assertEquals(
            FortschrittStatus.BESTANDEN,
            fortschritt.getStatus()
        );

        assertEquals(
            new BigDecimal("1.7"),
            fortschritt.getNote()
        );
    }

    @Test
    void vorausschauendePlanungHebtTatsaechlicheBelegungssperreNichtAuf() {
        Modul nv = erstelleModul(10L, "B11", 1, 6);
        Modul ziel = erstelleModul(20L, "B21", 2, 6);

        when(modulRepository.findByStudienordnungId(1L))
        .thenReturn(List.of(nv, ziel));

        Fortschritt fortschritt = new Fortschritt(benutzerin, nv);

        fortschritt.setStatus(FortschrittStatus.OFFEN);

        when(fortschrittRepository.findAllForUser(1L)).thenReturn(List.of(fortschritt));

        ModulVoraussetzung regel = new ModulVoraussetzung(ziel, nv, VoraussetzungTyp.NV);

        when(voraussetzungRepository.findAllByStudienordnungId(1L))
        .thenReturn(List.of(regel));

        when(voraussetzungRepository.findByModul_Id(20L)).thenReturn(List.of(regel));

        when(lpRepository.findByModul_Id(20L)).thenReturn(List.of());

        // Die geplante Voraussetzung gilt als voraussichtlich erfüllt.
        assertTrue(service.ermittleHinweise(
            benutzerin,
            plan(
                semester(1, 10L),
                semester(2, 20L)
            )
        ).isEmpty());

        // Die tatsächliche Belegung bleibt weiterhin nicht möglich.
        assertThrows(
            BelegungsregelException.class,
            () -> belegungsregelService.pruefeBelegung(
                benutzerin, ziel
            )
        );

        assertEquals(FortschrittStatus.OFFEN, fortschritt.getStatus());

        assertNull(fortschritt.getNote());

        verify(fortschrittRepository, never()).save(any());
        verify(fortschrittRepository, never()).delete(any());
    }

    @Test
    void doppelteModuleWerdenBeiDerPlanungspruefungAbgelehnt() {

        Modul modul = erstelleModul(10L, "B11", 1, 6);

        when(modulRepository.findByStudienordnungId(1L)).thenReturn(List.of(modul));

        assertThrows(
            IllegalArgumentException.class,
            () -> service.ermittleHinweise(
                benutzerin,
                plan(
                    semester(1, 10L),
                    semester(2, 10L)
                )
            )
        );
    }

    @Test
    void moduleAusserhalbDerEigenenStudienordnungWerdenAbgelehnt() {

        Modul eigenesModul = erstelleModul(10L, "B11", 1, 6);

        when(modulRepository.findByStudienordnungId(1L)).thenReturn(List.of(eigenesModul));

        assertThrows(
            IllegalArgumentException.class,
            () -> service.ermittleHinweise(
                benutzerin,
                plan(semester(1, 99L))
            )
        );
    }
}
