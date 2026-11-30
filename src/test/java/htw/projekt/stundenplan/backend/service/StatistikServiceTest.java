package htw.projekt.stundenplan.backend.service;
import htw.projekt.stundenplan.backend.entity.WahlpflichtAuswahl;
import htw.projekt.stundenplan.backend.entity.WahlpflichtOption;
import htw.projekt.stundenplan.backend.entity.Benutzerkonto;
import htw.projekt.stundenplan.backend.entity.Studienordnung;
import htw.projekt.stundenplan.backend.entity.Modul;
import htw.projekt.stundenplan.backend.entity.Fortschritt;
import htw.projekt.stundenplan.backend.enums.FortschrittStatus;
import htw.projekt.stundenplan.backend.dto.StatistikDTO;
import htw.projekt.stundenplan.backend.enums.Rolle;
import htw.projekt.stundenplan.backend.repository.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Testet die Berechnung der Statistik.
 *
 * @author Danusika Kirupakaran
 */
class StatistikServiceTest {

    @Test
    void kohorteOhneStudierendeLiefertLeereStatistik() {
        BenutzerkontoRepository benutzerRepository =
                mock(BenutzerkontoRepository.class);

        StatistikService service = new StatistikService(
                benutzerRepository,
                mock(FortschrittRepository.class),
                mock(ModulRepository.class),
                mock(WahlpflichtAuswahlRepository.class),
                mock(WahlpflichtOptionRepository.class));

        // Für diesen Test hat die Kohorte keine Studierenden.
        when(benutzerRepository.findByStudienjahrgangAndRolle(
                "WiSe20", Rolle.ROLE_STUDENT))
                .thenReturn(List.of());

        StatistikDTO ergebnis = service.getStatistik("WiSe20");

        // Prüft den Jahrgang, den Durchschnitt und die Semesterliste.
        assertEquals("WiSe20", ergebnis.kohorte());
        assertEquals(0.0, ergebnis.durchschnittFortschritt(), 0.001);
        assertTrue(ergebnis.semesterListe().isEmpty());
    }
    @Test
void bestandenesModulWirdRichtigBerechnet() {
    BenutzerkontoRepository benutzerRepository =
            mock(BenutzerkontoRepository.class);
    FortschrittRepository fortschrittRepository =
            mock(FortschrittRepository.class);
    ModulRepository modulRepository = mock(ModulRepository.class);
    WahlpflichtAuswahlRepository auswahlRepository =
            mock(WahlpflichtAuswahlRepository.class);
    WahlpflichtOptionRepository optionRepository =
            mock(WahlpflichtOptionRepository.class);

    StatistikService service = new StatistikService(
            benutzerRepository, fortschrittRepository, modulRepository,
            auswahlRepository, optionRepository);

    // Die Studentin benötigt insgesamt 180 ECTS.
    Studienordnung ordnung = mock(Studienordnung.class);
    when(ordnung.getId()).thenReturn(1L);
    when(ordnung.getGesamtEcts()).thenReturn(180);

    Benutzerkonto person = mock(Benutzerkonto.class);
    when(person.getId()).thenReturn(1L);
    when(person.getStudienordnung()).thenReturn(ordnung);

    // Das Modul gehört zum ersten Semester und hat 6 ECTS.
    Modul modul = mock(Modul.class);
    when(modul.getId()).thenReturn(10L);
    when(modul.getSemester()).thenReturn(1);
    when(modul.getEcts()).thenReturn(6);

    Fortschritt eintrag = new Fortschritt(person, modul);
    eintrag.setStatus(FortschrittStatus.BESTANDEN);

    // Legt fest, welche Daten die Repositories zurückgeben.
   // Diese Studentin hat noch keine Module eingetragen.
Benutzerkonto ohneEintrag = mock(Benutzerkonto.class);
when(ohneEintrag.getId()).thenReturn(2L);
when(ohneEintrag.getStudienordnung()).thenReturn(ordnung);

List<Benutzerkonto> studierende = List.of(person, ohneEintrag);

// Beide Studentinnen sind registriert.
when(benutzerRepository.findByStudienjahrgangAndRolle(
        "WiSe20", Rolle.ROLE_STUDENT))
        .thenReturn(studierende);

// Nur die erste Studentin hat einen Moduleintrag.
when(fortschrittRepository.findByBenutzerIn(studierende))
        .thenReturn(List.of(eintrag));

when(modulRepository.findByStudienordnungId(1L))
        .thenReturn(List.of(modul));

when(auswahlRepository.findByBenutzerIn(studierende))
        .thenReturn(List.of());

when(optionRepository.findBySlotModulStudienordnungId(1L))
        .thenReturn(List.of());

    StatistikDTO ergebnis = service.getStatistik("WiSe20");

    // Prüft den gesamten Fortschritt und die Semesterwerte.
    assertEquals(6.0 / 180 * 100,
            ergebnis.durchschnittFortschritt(), 0.001);
    assertEquals(1, ergebnis.semesterListe().size());

    var semester = ergebnis.semesterListe().get(0);
    assertEquals(1, semester.semester().intValue());
    assertEquals(100.0, semester.fortschritt(), 0.001);
    assertEquals(100.0, semester.bestandeneKurse(), 0.001);
    assertEquals(1L, semester.personen());
}
@Test
void wahlpflichtmodulWirdNichtDoppeltGezaehlt() {
    BenutzerkontoRepository benutzerRepository =
            mock(BenutzerkontoRepository.class);
    FortschrittRepository fortschrittRepository =
            mock(FortschrittRepository.class);
    ModulRepository modulRepository = mock(ModulRepository.class);
    WahlpflichtAuswahlRepository auswahlRepository =
            mock(WahlpflichtAuswahlRepository.class);
    WahlpflichtOptionRepository optionRepository =
            mock(WahlpflichtOptionRepository.class);

    StatistikService service = new StatistikService(
            benutzerRepository, fortschrittRepository, modulRepository,
            auswahlRepository, optionRepository);

    Studienordnung ordnung = mock(Studienordnung.class);
    when(ordnung.getId()).thenReturn(1L);
    when(ordnung.getGesamtEcts()).thenReturn(180);

    Benutzerkonto person = mock(Benutzerkonto.class);
    when(person.getId()).thenReturn(1L);
    when(person.getStudienordnung()).thenReturn(ordnung);

    // Der Wahlpflichtplatz gehört zum ersten Semester.
    Modul platz = mock(Modul.class);
    when(platz.getId()).thenReturn(10L);
    when(platz.getSemester()).thenReturn(1);
    when(platz.getEcts()).thenReturn(6);

    // Der gewählte Kurs hat im Katalog eine andere Semesternummer.
    Modul wahlModul = mock(Modul.class);
    when(wahlModul.getId()).thenReturn(20L);
    when(wahlModul.getSemester()).thenReturn(5);
    when(wahlModul.getEcts()).thenReturn(6);

    Fortschritt platzEintrag = new Fortschritt(person, platz);
    Fortschritt wahlEintrag = new Fortschritt(person, wahlModul);
    wahlEintrag.setStatus(FortschrittStatus.BESTANDEN);

    when(benutzerRepository.findByStudienjahrgangAndRolle(
            "WiSe20", Rolle.ROLE_STUDENT))
            .thenReturn(List.of(person));

    when(fortschrittRepository.findByBenutzerIn(List.of(person)))
            .thenReturn(List.of(platzEintrag, wahlEintrag));

    when(modulRepository.findByStudienordnungId(1L))
            .thenReturn(List.of(platz, wahlModul));

    // Erstellt die Wahlmöglichkeit und die Auswahl vor den Abfragen.
    WahlpflichtOption option = new WahlpflichtOption(platz, wahlModul);
    WahlpflichtAuswahl auswahl =
        new WahlpflichtAuswahl(person, platz, wahlModul);

    when(optionRepository.findBySlotModulStudienordnungId(1L))
        .thenReturn(List.of(option));

    when(auswahlRepository.findByBenutzerIn(List.of(person)))
        .thenReturn(List.of(auswahl));
    StatistikDTO ergebnis = service.getStatistik("WiSe20");

    // Die 6 ECTS dürfen nur einmal zählen.
    assertEquals(6.0 / 180 * 100,
            ergebnis.durchschnittFortschritt(), 0.001);

    // Der Kurs zählt zum Semester seines Wahlpflichtplatzes.
    assertEquals(1, ergebnis.semesterListe().size());
    var semester = ergebnis.semesterListe().get(0);
    assertEquals(1, semester.semester().intValue());
    assertEquals(100.0, semester.fortschritt(), 0.001);
    assertEquals(100.0, semester.bestandeneKurse(), 0.001);
    assertEquals(1L, semester.personen());
}
}