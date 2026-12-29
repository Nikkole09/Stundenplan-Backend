package htw.projekt.stundenplan.backend.service;

import java.util.Set;

import org.springframework.stereotype.Service;

import htw.projekt.stundenplan.backend.entity.Angebotssemester;
import htw.projekt.stundenplan.backend.entity.Modul;

@Service
public class SemesterplanPruefungsService {
    private final SemesterplanVoraussetzungsService voraussetzungsService;

    public SemesterplanPruefungsService(SemesterplanVoraussetzungsService voraussetzungsService) {
        this.voraussetzungsService = voraussetzungsService;
    }

    // Ermittelt das reguläre Angebotssemester eines Moduls.
    private Angebotssemester ermittleAngebotssemester(Modul modul) {

        // Angaben aus der Adminverwaltung haben Vorrang.
        if (modul.getAngebotssemester() != null) {
            return modul.getAngebotssemester();
        }

        String nummer = modul.getNummer();

        Integer fachsemester = modul.getSemester();

        String studienordnung = modul.getStudienordnung().getKennung();

        // Nur reguläre Module mit gültiger Fachsemesterangabe.
        if (nummer == null || !nummer.matches("B\\d{2}") 
            || fachsemester == null
            || fachsemester < 1
        ){ return null;}

        // Flexible Modulangebote der beiden Studienordnungen.
        Set<String> flexibleModule;

        if ("08/24".equals(studienordnung)) {
            flexibleModule = Set.of(
                "B16", "B26",
                "B41", "B54",
                "B63", "B64"
            );
        } else if ("17/14".equals(studienordnung)) {
            flexibleModule = Set.of(
                "B16", "B26",
                "B41", "B55",
                "B56", "B57"
            );
        } else { return null; }

        // Bei flexiblen Angeboten keine unbegründete Zuordnung.
        if (flexibleModule.contains(nummer)) {
            return null;
        }

        // Reguläre Fachsemester eines Winterstudiengangs.
        return fachsemester % 2 == 0
        ? Angebotssemester.SOMMERSEMESTER
        : Angebotssemester.WINTERSEMESTER;
    }

}