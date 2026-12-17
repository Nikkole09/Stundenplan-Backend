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
import java.util.ArrayList;
import java.util.Map;
import java.util.stream.Collectors;
import htw.projekt.stundenplan.backend.dto.dashboard.DashboardModule.Voraussetzung;

@Service
public class BelegungsregelService {

    private final ModulVoraussetzungRepository voraussetzungRepository;
    private final FortschrittRepository fortschrittRepository;

    public BelegungsregelService(ModulVoraussetzungRepository voraussetzungRepository, FortschrittRepository fortschrittRepository) {
        this.voraussetzungRepository = voraussetzungRepository;
        this.fortschrittRepository = fortschrittRepository;
    }
    // Die Belegungssperre verwendet dieselbe Auswertung wie das Dashboard.
    @Transactional(readOnly = true)
    public void pruefeBelegung(Benutzerkonto user, Modul modul) { 
        for (Voraussetzung v : ermittleVoraussetzungen(user, modul)) {
            if ("NV".equals(v.typ()) && !v.erfuellt()) {
                if (v.erforderlicheLp() != null) {
                    ablehnen("Du benötigst mindestens " + v.erforderlicheLp()
                        + " LP. Dir fehlen noch " + (v.erforderlicheLp() - v.erreichteLp()) + " LP.");
                } else {
                    ablehnen(v.beschreibung() + " muss zuerst bestanden werden.");
                }
            }
        }
    }
    // Ermittelt notwendige und empfohlene Voraussetzungen.
    @Transactional(readOnly = true)
    public List<Voraussetzung> ermittleVoraussetzungen(Benutzerkonto user, Modul modul) {

        List<Fortschritt> fortschritte =
        fortschrittRepository.findAllForUser(user.getId());

    List<ModulVoraussetzung> voraussetzungen = new ArrayList<>();

    for (VoraussetzungTyp typ : List.of(
            VoraussetzungTyp.NV, VoraussetzungTyp.EV)) {

        voraussetzungen.addAll(
            voraussetzungRepository
                .findByModul_IdAndVoraussetzungTyp(modul.getId(), typ)
        );
    }

    return ermittleVoraussetzungen(
        user, modul, fortschritte, voraussetzungen
    );
}

// Wertet bereits geladene Fortschritte und Voraussetzungen aus.
private List<Voraussetzung> ermittleVoraussetzungen(
        Benutzerkonto user,
        Modul modul,
        List<Fortschritt> fortschritte,
        List<ModulVoraussetzung> voraussetzungen) {

    // Bestandene Module der eigenen Studienordnung ermitteln.
    List<Modul> bestandeneModule = fortschritte.stream()
        .filter(f -> f.getStatus() == FortschrittStatus.BESTANDEN)
        .map(Fortschritt::getModul)
        .filter(m -> m.getStudienordnung().getId()
            .equals(user.getStudienordnung().getId()))
        .collect(Collectors.toMap(Modul::getId, m -> m, (a, b) -> a))
        .values()
        .stream()
        .toList();

    List<Voraussetzung> ergebnis = new ArrayList<>();

    // Notwendige und empfohlene Voraussetzungen überprüfen.
    for (VoraussetzungTyp typ : List.of(
            VoraussetzungTyp.NV, VoraussetzungTyp.EV)) {

        for (ModulVoraussetzung v : voraussetzungen) {

            if (v.getVoraussetzungTyp() != typ) {
                continue;
            }

            Modul benoetigt = v.getVorausgesetztesModul();

            boolean bestanden = bestandeneModule.stream()
                .anyMatch(m -> m.getId().equals(benoetigt.getId()));

            ergebnis.add(new Voraussetzung(
                typ.name(),
                benoetigt.getName() + " (" + benoetigt.getNummer() + ")",
                bestanden,
                null,
                null
            ));
        }
    }

    // Zusätzliche LP-Voraussetzungen berücksichtigen.
    pruefeLeistungspunkte(user, modul, bestandeneModule, ergebnis);

    return ergebnis;
}

// Ermittelt die Voraussetzungen aller Dashboard-Module gemeinsam.
@Transactional(readOnly = true)
public Map<Long, List<Voraussetzung>> ermittleDashboardVoraussetzungen(
        Benutzerkonto user,
        List<Modul> module,
        List<Fortschritt> fortschritte) {

    // Voraussetzungen einmal laden und nach Modul-ID gruppieren.
    Map<Long, List<ModulVoraussetzung>> voraussetzungenNachModul =
        voraussetzungRepository
            .findAllByStudienordnungId(user.getStudienordnung().getId())
            .stream()
            .collect(Collectors.groupingBy(v -> v.getModul().getId()));

    // Bereits geladene Daten für alle Module wiederverwenden.
    return module.stream()
        .collect(Collectors.toMap(
            Modul::getId,
            modul -> ermittleVoraussetzungen(
                user,
                modul,
                fortschritte,
                voraussetzungenNachModul.getOrDefault(
                    modul.getId(), List.of()
                )
            )
        ));
    }

    // Prüft die LP-Regeln der jeweiligen Studienordnung.
    private void pruefeLeistungspunkte(Benutzerkonto user, Modul modul, List<Modul> bestandeneModule, List<Voraussetzung> ergebnis) {
        String studienordnung = user.getStudienordnung().getKennung();
        String nummer = modul.getNummer();

        // WP-Katalogeinträge nicht zusätzlich zu Pflicht-Slots zählen.
        List<Modul> relevanteModule = bestandeneModule.stream()
        .filter(m -> !m.getNummer().matches("(?i)WP\\d+"))
        .filter(m -> !m.getId().equals(modul.getId())).toList();

        int gesamtLp = relevanteModule.stream().mapToInt(Modul::getEcts).sum();

        if ("08/24".equals(studienordnung)) {
            switch (nummer) {
                case "B43" -> pruefeMindestLp(gesamtLp, 60, ergebnis);
                case "B66" -> pruefeMindestLp(gesamtLp, 151, ergebnis);
                case "B65" -> {
                    pruefeBestanden(relevanteModule, "B66", ergebnis);
                    pruefeMindestLp(gesamtLp, 177, ergebnis);
                }
                default -> {// Keine zusätzlichen LP-Voraussetzungen.
                }
            }

        } else if ("17/14".equals(studienordnung)) {
            switch (nummer) {
                case "B42" -> pruefeMindestLp(
                    lpBisSemester(relevanteModule, 3), 90, ergebnis
                    );

                case "B64" -> pruefeMindestLp(
                    lpBisSemester(relevanteModule, 5), 154, ergebnis
                    );

                case "B63" -> {
                    pruefeBestanden(relevanteModule, "B64", ergebnis);
                    pruefeMindestLp(gesamtLp, 177, ergebnis);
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

    // LP-Regel als Ergebnis zurückgeben, statt sofort abzubrechen.
    private void pruefeMindestLp(int vorhanden, int erforderlich, List<Voraussetzung> ergebnis) {
        ergebnis.add(new Voraussetzung("NV", "Mindestens " + erforderlich + " LP",
            vorhanden >= erforderlich, erforderlich, vorhanden));
    }

    // Verhindert doppelte Modulvoraussetzungen.
    private void pruefeBestanden(List<Modul> module, String nummer, 
                                 List<Voraussetzung> ergebnis) {

         if (ergebnis.stream().anyMatch(v -> 
             "NV".equals(v.typ()) && 
             v.beschreibung().endsWith("(" + nummer + ")"))){
             return;
        }

        boolean bestanden = module.stream()
            .anyMatch(m -> nummer.equals(m.getNummer()));
            
        ergebnis.add(new Voraussetzung(
            "NV", 
            "Bachelorarbeit (" + nummer + ")", 
            bestanden, 
            null, 
            null
        ));

    }

    // Verhindert die Speicherung bei fehlenden Voraussetzungen.
    private void ablehnen(String nachricht) {
     throw new BelegungsregelException("Belegung nicht möglich: " + nachricht);
    }
    }