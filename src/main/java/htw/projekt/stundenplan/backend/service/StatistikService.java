package htw.projekt.stundenplan.backend.service;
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

    // Spring übergibt die Repositories für Benutzerkonten, Fortschritte und Module.
    public StatistikService(
            BenutzerkontoRepository benutzerkontoRepository,
            FortschrittRepository fortschrittRepository,
            ModulRepository modulRepository) {

        this.benutzerkontoRepository = benutzerkontoRepository;
        this.fortschrittRepository = fortschrittRepository;
        this.modulRepository = modulRepository;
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
    }
