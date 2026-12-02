package htw.projekt.stundenplan.backend.service;
import htw.projekt.stundenplan.backend.dto.StatistikDTO;
import org.springframework.transaction.annotation.Transactional;
import java.util.TreeSet;
import htw.projekt.stundenplan.backend.enums.Rolle;
import htw.projekt.stundenplan.backend.entity.WahlpflichtAuswahl;
import htw.projekt.stundenplan.backend.entity.FortschrittId;
import java.util.Map;
import java.util.HashMap;
import htw.projekt.stundenplan.backend.entity.WahlpflichtOption;
import htw.projekt.stundenplan.backend.repository.WahlpflichtOptionRepository;
import htw.projekt.stundenplan.backend.repository.WahlpflichtAuswahlRepository;
import htw.projekt.stundenplan.backend.dto.SemesterStatistikDTO;
import htw.projekt.stundenplan.backend.entity.Modul;
import htw.projekt.stundenplan.backend.enums.FortschrittStatus;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import htw.projekt.stundenplan.backend.repository.BenutzerkontoRepository;
import htw.projekt.stundenplan.backend.repository.FortschrittRepository;
import htw.projekt.stundenplan.backend.repository.ModulRepository;
import org.springframework.stereotype.Service;
import htw.projekt.stundenplan.backend.entity.Benutzerkonto;
import htw.projekt.stundenplan.backend.entity.Fortschritt;
import java.util.List;

/**
 * Berechnet die Statistik eines Studienjahrgangs.
 * Zählt nur Studierende, die Module eingetragen haben.
 * Zeigt Fortschritt, bestandene Kurse und Personen pro Semester.
 * Gibt keine Namen oder einzelnen Noten aus.
 *
 * @author Danusika Kirupakaran
 */
@Service
public class StatistikService {

    private final BenutzerkontoRepository benutzerkontoRepository;
    private final FortschrittRepository fortschrittRepository;
    private final ModulRepository modulRepository;
    private final WahlpflichtAuswahlRepository wahlpflichtAuswahlRepository;
    private final WahlpflichtOptionRepository wahlpflichtOptionRepository;

    // Lädt die Studierenden des ausgewählten Jahrgangs.
private List<Benutzerkonto> ladeStudierende(String kohorte) {
    return benutzerkontoRepository.findByStudienjahrgangAndRolle(
            kohorte, Rolle.ROLE_STUDENT);
}

// Lädt die Moduleinträge der Studierenden.
private List<Fortschritt> ladeEintraege(
        List<Benutzerkonto> studierende) {

    if (studierende.isEmpty()) {
        return List.of();
    }

    return fortschrittRepository.findByBenutzerIn(studierende);
}

    // Spring übergibt die Repositories für Benutzerkonten, Fortschritte und Module.
    public StatistikService(
            BenutzerkontoRepository benutzerkontoRepository,
            FortschrittRepository fortschrittRepository,
            ModulRepository modulRepository,
            WahlpflichtAuswahlRepository wahlpflichtAuswahlRepository,
            WahlpflichtOptionRepository wahlpflichtOptionRepository) {

        this.benutzerkontoRepository = benutzerkontoRepository;
        this.fortschrittRepository = fortschrittRepository;
        this.modulRepository = modulRepository;
        this.wahlpflichtAuswahlRepository = wahlpflichtAuswahlRepository;
        this.wahlpflichtOptionRepository = wahlpflichtOptionRepository;
    }
    // Berechnet die gesamte Statistik der ausgewählten Kohorte.
@Transactional(readOnly = true)
public StatistikDTO getStatistik(String kohorte) {

    List<Benutzerkonto> studierende = ladeStudierende(kohorte);

    if (studierende.isEmpty()) {
        return new StatistikDTO(kohorte, 0, List.of());
    }

    // Lädt und prüft die Moduleinträge.
    List<Fortschritt> eintraege = ladeEintraege(studierende);
    eintraege = ordneWahlpflichtZu(studierende, eintraege);
    eintraege = filterePassendeEintraege(studierende, eintraege);

    // Berechnet den gesamten Fortschritt.
    List<Benutzerkonto> teilnehmende =
            findeTeilnehmende(studierende, eintraege);

    double durchschnitt = berechneDurchschnitt(
            teilnehmende, findeBestandene(eintraege));

    // Sammelt die Fachsemester in der richtigen Reihenfolge.
    Set<Integer> semesterNummern = new TreeSet<>();

    for (Benutzerkonto person : studierende) {
        for (Modul modul : ladeVorgeseheneModule(
                person.getStudienordnung().getId())) {
            semesterNummern.add(modul.getSemester());
        }
    }

    // Erstellt die Semesterliste.
    List<SemesterStatistikDTO> semesterListe = new ArrayList<>();

    for (Integer semester : semesterNummern) {
        semesterListe.add(
                berechneSemester(semester, teilnehmende, eintraege));
    }

    return new StatistikDTO(kohorte, durchschnitt, semesterListe);
}

    // Berechnet den Studienfortschritt der ganzen Kohorte in Prozent.
    private double berechneDurchschnitt(
    List<Benutzerkonto> studierende,
    List<Fortschritt> bestandeneFortschritte) {

long gesamtEcts = 0;
long bestandeneEcts = 0;

// Addiert die benötigten ECTS aller Studierenden.
for (Benutzerkonto person : studierende) {
    gesamtEcts += person.getStudienordnung().getGesamtEcts();
}

// Addiert die ECTS der bestandenen Module.
for (Fortschritt fortschritt : bestandeneFortschritte) {
    bestandeneEcts += fortschritt.getModul().getEcts();
}

// Verhindert eine Division durch null.
if (gesamtEcts == 0) {
    return 0;
}

return bestandeneEcts * 100.0 / gesamtEcts;
}


// Findet die Studierenden, die Module eingetragen haben.
private List<Benutzerkonto> findeTeilnehmende(
    List<Benutzerkonto> studierende,
    List<Fortschritt> eintraege) {

// Merkt sich jede Person mit einem Eintrag nur einmal.
Set<Long> personenIds = new HashSet<>();

for (Fortschritt eintrag : eintraege) {
    personenIds.add(eintrag.getBenutzer().getId());
}

List<Benutzerkonto> teilnehmende = new ArrayList<>();

// Übernimmt nur Studierende, deren ID gefunden wurde.
for (Benutzerkonto person : studierende) {
    if (personenIds.contains(person.getId())) {
        teilnehmende.add(person);
    }
}

return teilnehmende;
}

// Findet die Moduleinträge für ein bestimmtes Fachsemester.
private List<Fortschritt> findeSemesterEintraege(
    List<Fortschritt> eintraege,
    int semester) {

List<Fortschritt> semesterEintraege = new ArrayList<>();

for (Fortschritt eintrag : eintraege) {
    if (eintrag.getModul().getSemester().equals(semester)) {
        semesterEintraege.add(eintrag);
    }
}

return semesterEintraege;
}
// Bestandene Module werden ausgewählt.
private List<Fortschritt> findeBestandene(
    List<Fortschritt> eintraege) {

List<Fortschritt> bestandene = new ArrayList<>();

for (Fortschritt eintrag : eintraege) {
    if (eintrag.getStatus() == FortschrittStatus.BESTANDEN) {
        bestandene.add(eintrag);
    }
}

return bestandene;
}

// Die Statistik für ein Fachsemester wird hier berechnet.
private SemesterStatistikDTO berechneSemester(
    int semester,
    List<Benutzerkonto> studierende,
    List<Fortschritt> eintraege) {

List<Fortschritt> semesterEintraege =
        findeSemesterEintraege(eintraege, semester);

List<Benutzerkonto> teilnehmende =
        findeTeilnehmende(studierende, semesterEintraege);

List<Fortschritt> bestandene =
        findeBestandene(semesterEintraege);

long gesamtEcts = 0;
long gesamtKurse = 0;
long bestandeneEcts = 0;

// // Zählt die vorgesehenen Module und ECTS pro Semester.
for (Benutzerkonto person : teilnehmende) {
    // Lädt die benötigten Module für diese Studentin.
    List<Modul> module = ladeVorgeseheneModule(
            person.getStudienordnung().getId());

    for (Modul modul : module) {
        if (modul.getSemester().equals(semester)) {
            gesamtEcts += modul.getEcts();
            gesamtKurse++;
        }
    }
}

// Die ECT Punkte  der bestandenen Module werden zusammengezählt.
for (Fortschritt eintrag : bestandene) {
    bestandeneEcts += eintrag.getModul().getEcts();
}

double fortschritt = 0;
double bestandeneKurse = 0;

if (gesamtEcts > 0) {
    fortschritt = bestandeneEcts * 100.0 / gesamtEcts;
}

if (gesamtKurse > 0) {
    bestandeneKurse = bestandene.size() * 100.0 / gesamtKurse;
}

return new SemesterStatistikDTO(
        semester, fortschritt, bestandeneKurse, teilnehmende.size());
}

// Lädt die benötigten Module der Studienordnung.
private List<Modul> ladeVorgeseheneModule(Long studienordnungId) {

    List<Modul> module =
            modulRepository.findByStudienordnungId(studienordnungId);

    List<WahlpflichtOption> optionen = wahlpflichtOptionRepository
            .findBySlotModulStudienordnungId(studienordnungId);

    Set<Long> wahlModuleIds = new HashSet<>();
    Set<Long> platzIds = new HashSet<>();

    // Merkt sich die Wahlpflichtplätze und ihre Auswahlmöglichkeiten.
    for (WahlpflichtOption option : optionen) {
        platzIds.add(option.getSlotModul().getId());
        wahlModuleIds.add(option.getWahlModul().getId());
    }

    List<Modul> ergebnis = new ArrayList<>();

    // Behält normale Module und Wahlpflichtplätze.
    for (Modul modul : module) {
        if (!wahlModuleIds.contains(modul.getId())
                || platzIds.contains(modul.getId())) {
            ergebnis.add(modul);
        }
    }

    return ergebnis;
}

// Ordnet gewählte Wahlpflichtmodule ihren Plätzen zu.
private List<Fortschritt> ordneWahlpflichtZu(
    List<Benutzerkonto> studierende,
    List<Fortschritt> eintraege) {

Map<FortschrittId, Fortschritt> nachId = new HashMap<>();

// Merkt sich die vorhandenen Einträge.
for (Fortschritt eintrag : eintraege) {
    nachId.put(eintrag.getId(), eintrag);
}

List<WahlpflichtAuswahl> auswahl =
        wahlpflichtAuswahlRepository.findByBenutzerIn(studierende);

for (WahlpflichtAuswahl wahl : auswahl) {
    FortschrittId wahlId = new FortschrittId(
            wahl.getBenutzer().getId(),
            wahl.getWahlModul().getId());

    Fortschritt eintrag = nachId.remove(wahlId);

    if (eintrag != null) {
        // Übernimmt den Status für den Wahlpflichtplatz.
        Fortschritt platzEintrag = new Fortschritt(
                wahl.getBenutzer(), wahl.getSlotModul());

        platzEintrag.setStatus(eintrag.getStatus());
        nachId.put(platzEintrag.getId(), platzEintrag);
    }
}

return new ArrayList<>(nachId.values());
}

// Behält nur Einträge zu den benötigten Modulen.
private List<Fortschritt> filterePassendeEintraege(
    List<Benutzerkonto> studierende,
    List<Fortschritt> eintraege) {

List<Fortschritt> ergebnis = new ArrayList<>();

for (Benutzerkonto person : studierende) {
    List<Modul> module = ladeVorgeseheneModule(
            person.getStudienordnung().getId());

    Set<Long> modulIds = new HashSet<>();

    // Merkt sich die benötigten Module dieser Studentin.
    for (Modul modul : module) {
        modulIds.add(modul.getId());
    }

    // Übernimmt ihre passenden Moduleinträge.
    for (Fortschritt eintrag : eintraege) {
        if (eintrag.getBenutzer().getId().equals(person.getId())
                && modulIds.contains(eintrag.getModul().getId())) {
            ergebnis.add(eintrag);
        }
    }
}

return ergebnis;
}

}


    
