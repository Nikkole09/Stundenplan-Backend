package htw.projekt.stundenplan.backend.service;

import htw.projekt.stundenplan.backend.entity.Benutzerkonto;
import htw.projekt.stundenplan.backend.entity.Modul;
import htw.projekt.stundenplan.backend.entity.Fortschritt;
import htw.projekt.stundenplan.backend.entity.ModulVoraussetzung;
import htw.projekt.stundenplan.backend.enums.FortschrittStatus;
import htw.projekt.stundenplan.backend.enums.VoraussetzungTyp;
import htw.projekt.stundenplan.backend.repository.FortschrittRepository;
import htw.projekt.stundenplan.backend.repository.ModulVoraussetzungRepository;
import htw.projekt.stundenplan.backend.exception.BelegungsregelException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class BelegungsregelService {

    private final ModulVoraussetzungRepository voraussetzungRepository;
    private final FortschrittRepository fortschrittRepository;

    public BelegungsregelService(ModulVoraussetzungRepository voraussetzungRepository, FortschrittRepository fortschrittRepository) {
        this.voraussetzungRepository = voraussetzungRepository;
        this.fortschrittRepository = fortschrittRepository;
    }

    // Prüft die notwendigen Voraussetzungen einer Belegung.
    @Transactional(readOnly = true)
    public void pruefeBelegung(Benutzerkonto user, Modul modul) {
        // Nur bestandene Module der eigenen Studienordnung laden.
        List<Modul> bestandeneModule = fortschrittRepository.findAllForUser(user.getId())
        .stream().filter(f -> f.getStatus() == FortschrittStatus.BESTANDEN)
        .map(Fortschritt::getModul).filter(m -> m.getStudienordnung().getId()
        .equals(user.getStudienordnung().getId())).toList();

        // Notwendige Modulvoraussetzungen aus der Datenbank laden.
        List<ModulVoraussetzung> voraussetzungen = voraussetzungRepository
        .findByModul_IdAndVoraussetzungTyp(modul.getId(), VoraussetzungTyp.NV);

        // Jede notwendige Voraussetzung überprüfen.
        for (ModulVoraussetzung voraussetzung : voraussetzungen) {
            Modul benoetigtesModul = voraussetzung.getVorausgesetztesModul();
            boolean bestanden = bestandeneModule.stream()
            .anyMatch(m -> m.getId().equals(benoetigtesModul.getId()));

            if (!bestanden) {
                ablehnen(
                    benoetigtesModul.getName() + " (" + benoetigtesModul.getNummer() + ") muss zuerst bestanden werden."
                );
            }
        }

        pruefeLeistungspunkte(user, modul, bestandeneModule); // Zusätzliche LP-Regeln überprüfen.
    }

    // Prüft die LP-Regeln der jeweiligen Studienordnung.
    private void pruefeLeistungspunkte(Benutzerkonto user, Modul modul, List<Modul> bestandeneModule) {
        String studienordnung = user.getStudienordnung().getKennung();
        String nummer = modul.getNummer();

        // WP-Katalogeinträge nicht zusätzlich zu Pflicht-Slots zählen.
        List<Modul> relevanteModule = bestandeneModule.stream()
        .filter(m -> !m.getNummer().matches("(?i)WP\\d+"))
        .filter(m -> !m.getId().equals(modul.getId())).toList();

        int gesamtLp = relevanteModule.stream().mapToInt(Modul::getEcts).sum();

        if ("08/24".equals(studienordnung)) {
            switch (nummer) {
                case "B43" -> pruefeMindestLp(gesamtLp, 60);
                case "B66" -> pruefeMindestLp(gesamtLp, 151);
                case "B65" -> {
                    pruefeBestanden(relevanteModule, "B66");
                    pruefeMindestLp(gesamtLp, 177);
                }
                default -> {// Keine zusätzlichen LP-Voraussetzungen.
                }
            }

        } else if ("17/14".equals(studienordnung)) {
            switch (nummer) {
                case "B42" -> pruefeMindestLp(
                    lpBisSemester(relevanteModule, 3), 90
                );

                case "B64" -> pruefeMindestLp(
                    lpBisSemester(relevanteModule, 5), 154
                );

                case "B63" -> {
                    pruefeBestanden(relevanteModule, "B64");
                    pruefeMindestLp(gesamtLp, 177);
                }
                default -> { // Keine zusätzlichen LP-Voraussetzungen.
                }
            }
        }
    }

    // Berechnet bestandene LP bis zu einem bestimmten Semester.
    private int lpBisSemester(List<Modul> module, int semester) {
        return module.stream()
        .filter(m -> m.getSemester() <= semester)
        .mapToInt(Modul::getEcts).sum();
    }

    // Prüft die erforderliche Mindestanzahl an LP.
    private void pruefeMindestLp(int vorhanden, int erforderlich) {
        if (vorhanden < erforderlich) {
            ablehnen(
                "Du benötigst mindestens " + erforderlich
                + " LP. Dir fehlen noch "
                + (erforderlich - vorhanden) + " LP."
            );
        }
    }

    // Prüft, ob ein bestimmtes Modul bestanden wurde.
    private void pruefeBestanden(List<Modul> module, String nummer) {
        boolean bestanden = module.stream()
        .anyMatch(m -> nummer.equals(m.getNummer()));

        if (!bestanden) {
            ablehnen(
            "Das Modul " + nummer
            + " muss zuerst bestanden werden."
            );
        }
    }

    // Verhindert die Speicherung bei fehlenden Voraussetzungen.
    private void ablehnen(String nachricht) {
     throw new BelegungsregelException("Belegung nicht möglich: " + nachricht);
    }
}