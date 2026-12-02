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
@Test
void statistikMitMehrerenStudierenden() {
    BenutzerkontoRepository benutzerRepository =
            mock(BenutzerkontoRepository.class);
    FortschrittRepository fortschrittRepository =
            mock(FortschrittRepository.class);
    ModulRepository modulRepository = mock(ModulRepository.class);

    StatistikService service = new StatistikService(
            benutzerRepository,
            fortschrittRepository,
            modulRepository,
            mock(WahlpflichtAuswahlRepository.class),
            mock(WahlpflichtOptionRepository.class));

    // Alle Studierenden benötigen 180 ECTS.
    Studienordnung ordnung = mock(Studienordnung.class);
    when(ordnung.getId()).thenReturn(1L);
    when(ordnung.getGesamtEcts()).thenReturn(180);

    // Erstellt drei Studierende für den Test.
    Benutzerkonto personA = mock(Benutzerkonto.class);
    Benutzerkonto personB = mock(Benutzerkonto.class);
    Benutzerkonto personC = mock(Benutzerkonto.class);

    when(personA.getId()).thenReturn(1L);
    when(personB.getId()).thenReturn(2L);
    when(personC.getId()).thenReturn(3L);

    when(personA.getStudienordnung()).thenReturn(ordnung);
    when(personB.getStudienordnung()).thenReturn(ordnung);
    when(personC.getStudienordnung()).thenReturn(ordnung);

    // Zwei Module mit jeweils 6 ECTS im ersten Semester.
    Modul modul1 = mock(Modul.class);
    when(modul1.getId()).thenReturn(10L);
    when(modul1.getSemester()).thenReturn(1);
    when(modul1.getEcts()).thenReturn(6);

    Modul modul2 = mock(Modul.class);
    when(modul2.getId()).thenReturn(20L);
    when(modul2.getSemester()).thenReturn(1);
    when(modul2.getEcts()).thenReturn(6);

    // Person A hat beide Module bestanden.
    Fortschritt a1 = new Fortschritt(personA, modul1);
    a1.setStatus(FortschrittStatus.BESTANDEN);

    Fortschritt a2 = new Fortschritt(personA, modul2);
    a2.setStatus(FortschrittStatus.BESTANDEN);

    // Person B hat ein Modul bestanden.
    Fortschritt b1 = new Fortschritt(personB, modul1);
    b1.setStatus(FortschrittStatus.BESTANDEN);

    // Person C hat ein Modul belegt.
    Fortschritt c1 = new Fortschritt(personC, modul1);
    c1.setStatus(FortschrittStatus.BELEGT);

    List<Benutzerkonto> studierende =
            List.of(personA, personB, personC);

    when(benutzerRepository.findByStudienjahrgangAndRolle(
            "WiSe20", Rolle.ROLE_STUDENT))
            .thenReturn(studierende);

    when(fortschrittRepository.findByBenutzerIn(studierende))
            .thenReturn(List.of(a1, a2, b1, c1));

    when(modulRepository.findByStudienordnungId(1L))
            .thenReturn(List.of(modul1, modul2));

    StatistikDTO ergebnis = service.getStatistik("WiSe20");

    // Prüft den gesamten Studienfortschritt.
    assertEquals(3.333, ergebnis.durchschnittFortschritt(), 0.001);

    // Prüft die Werte des ersten Semesters.
    assertEquals(1, ergebnis.semesterListe().size());

    var semester = ergebnis.semesterListe().get(0);
    assertEquals(50.0, semester.fortschritt(), 0.001);
    assertEquals(50.0, semester.bestandeneKurse(), 0.001);
    assertEquals(3L, semester.personen());
}
}