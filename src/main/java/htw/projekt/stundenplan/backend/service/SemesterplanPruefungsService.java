package htw.projekt.stundenplan.backend.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import htw.projekt.stundenplan.backend.dto.dashboard.DashboardModule.Voraussetzung;
import htw.projekt.stundenplan.backend.dto.semesterplan.SemesterplanPlanungshinweis;
import htw.projekt.stundenplan.backend.dto.semesterplan.SemesterplanPruefungResponse;
import htw.projekt.stundenplan.backend.dto.semesterplan.SemesterplanSaveRequest;
import htw.projekt.stundenplan.backend.dto.semesterplan.SemesterplanVoraussetzungshinweis;
import htw.projekt.stundenplan.backend.entity.Angebotssemester;
import htw.projekt.stundenplan.backend.entity.Benutzerkonto;
import htw.projekt.stundenplan.backend.entity.Modul;
import htw.projekt.stundenplan.backend.util.Semesterzeitraum;

@Service
public class SemesterplanPruefungsService {
    private final SemesterplanVoraussetzungsService voraussetzungsService;

    public SemesterplanPruefungsService(SemesterplanVoraussetzungsService voraussetzungsService) {
        this.voraussetzungsService = voraussetzungsService;
    }

    // Ermittelt das reguläre Angebotssemester eines Moduls.
    static Angebotssemester ermittleAngebotssemester(Modul modul) {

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

    // Prüft, ob das Modul im vorgesehenen Semester angeboten wird.
    static boolean passtZumAngebotssemester(Angebotssemester angebot, String zeitraum) {
        if (angebot == null || angebot == Angebotssemester.BEIDE) {
            return true;
        }

        return (angebot == Angebotssemester.WINTERSEMESTER && zeitraum.startsWith("WiSe"))
        || (angebot == Angebotssemester.SOMMERSEMESTER && zeitraum.startsWith("SoSe"));
    }

    // Ermittelt Hinweise bei unpassenden Angebotssemestern.
    private List<SemesterplanPlanungshinweis> ermittleAngebotshinweise(
        String studienbeginn,
        Map<Integer, List<Modul>> plan,
        Set<Long> zuPruefendeModulIds
    ){
        List<SemesterplanPlanungshinweis> hinweise = new ArrayList<>();

        for (var semester : plan.entrySet()) {
            for (Modul modul : semester.getValue()) {

                // Tatsächlich bestandene Module nicht erneut prüfen.
                if (!zuPruefendeModulIds.contains(modul.getId())) {
                    continue;
                }

                Angebotssemester angebot = ermittleAngebotssemester(modul);

                // Keine bekannte Einschränkung des Angebots.
                if (angebot == null || angebot == Angebotssemester.BEIDE) {
                    continue;
                }

                String zeitraum = Semesterzeitraum.berechnen(
                    studienbeginn,
                    semester.getKey()
                );

                boolean passt = passtZumAngebotssemester(angebot, zeitraum);

                if (!passt) {
                    String angebotszeitraum =
                    angebot == Angebotssemester.WINTERSEMESTER
                    ? "Wintersemester": "Sommersemester";

                    String begruendung;

                    if (modul.getAngebotssemester() != null) {

                        begruendung =
                        "Das Modul wird regulär nur im "
                        + angebotszeitraum
                        + " angeboten, ist aber für "
                        + zeitraum
                        + " eingeplant.";
                    }else {
                        begruendung =
                        "Das Modul ist laut regulärem Studienplan "
                        + "dem " + angebotszeitraum
                        + " zugeordnet, ist aber für "
                        + zeitraum
                        + " eingeplant.";
                    }
                    hinweise.add(
                        new SemesterplanPlanungshinweis(
                            modul.getId(),
                            semester.getKey(),
                            "ANGEBOTSSEMESTER",
                            begruendung,
                            null,
                            null,
                            null
                        )
                    );
                }
            }
        }
        return hinweise;
    }

    // Führt die Voraussetzungs- und Angebotsprüfung zusammen.
    @Transactional(readOnly = true)
    public SemesterplanPruefungResponse pruefeSemesterplan(
        Benutzerkonto user,
        SemesterplanSaveRequest request
    ){
        Map<Integer, List<Modul>> plan =
        voraussetzungsService.ladeGeplanteModule(
            user, request
        );

        Map<Long, List<Voraussetzung>> voraussetzungen = voraussetzungsService
        .ermittlePlanungsvoraussetzungenAusPlan(user, plan);

        List<SemesterplanPlanungshinweis> hinweise =
        ermittlePlanungshinweiseAusPlan(
            user.getStudienjahrgang(),
            plan,
            voraussetzungen
        );

        int anzahlKonflikte = hinweise.size();

        boolean hatKonflikte = anzahlKonflikte > 0;

        String zusammenfassung;

        if (!hatKonflikte) {
            zusammenfassung = "Keine Planungskonflikte vorhanden";
        } else if (anzahlKonflikte == 1) {
            zusammenfassung = "1 Planungskonflikt vorhanden";
        } else {
            zusammenfassung = anzahlKonflikte + " Planungskonflikte vorhanden";
        }

        return new SemesterplanPruefungResponse(
            hinweise,
            anzahlKonflikte,
            hatKonflikte,
            zusammenfassung
        );
    }

    // Erstellt gemeinsame Hinweise für manuelle und automatische Semesterpläne.
    List<SemesterplanPlanungshinweis> ermittlePlanungshinweiseAusPlan(
        String studienbeginn,
        Map<Integer, List<Modul>> plan,
        Map<Long, List<Voraussetzung>> voraussetzungen
    ){
        List<SemesterplanVoraussetzungshinweis> voraussetzungshinweise =
        voraussetzungsService.erstelleHinweiseAusPlan(
            plan, voraussetzungen
        );

        List<SemesterplanPlanungshinweis> hinweise = new ArrayList<>();

        // Fehlende NV, EV und LP-Voraussetzungen übernehmen.
        for (SemesterplanVoraussetzungshinweis hinweis : voraussetzungshinweise) {

            hinweise.add(
                new SemesterplanPlanungshinweis(
                    hinweis.modulId(),
                    hinweis.semesterNr(),
                    hinweis.typ(),
                    hinweis.begruendung(),
                    hinweis.erforderlicheLp(),
                    hinweis.erreichteLp(),
                    hinweis.fehlendeLp()
                )
            );
        }

        // Unpassende Angebotssemester berücksichtigen.
        hinweise.addAll(
            ermittleAngebotshinweise(
                studienbeginn,
                plan,
                voraussetzungen.keySet()
            )
        );

        hinweise.sort(
            Comparator.comparing(
                SemesterplanPlanungshinweis::semesterNr
            )
        );
        return hinweise;
    }
}