
package htw.projekt.stundenplan.backend.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import htw.projekt.stundenplan.backend.dto.dashboard.DashboardModule.Voraussetzung;
import htw.projekt.stundenplan.backend.entity.Benutzerkonto;
import htw.projekt.stundenplan.backend.entity.Fortschritt;
import htw.projekt.stundenplan.backend.entity.Modul;
import htw.projekt.stundenplan.backend.entity.ModulLpVoraussetzung;
import htw.projekt.stundenplan.backend.entity.ModulVoraussetzung;
import htw.projekt.stundenplan.backend.enums.FortschrittStatus;
import htw.projekt.stundenplan.backend.enums.VoraussetzungTyp;
import htw.projekt.stundenplan.backend.exception.BelegungsregelException;
import htw.projekt.stundenplan.backend.repository.FortschrittRepository;
import htw.projekt.stundenplan.backend.repository.ModulLpVoraussetzungRepository;
import htw.projekt.stundenplan.backend.repository.ModulVoraussetzungRepository;

@Service
public class BelegungsregelService {

    private final ModulVoraussetzungRepository voraussetzungRepository;
    private final FortschrittRepository fortschrittRepository;
    private final ModulLpVoraussetzungRepository lpRepository;

    public BelegungsregelService(
            ModulVoraussetzungRepository voraussetzungRepository,
            FortschrittRepository fortschrittRepository,
            ModulLpVoraussetzungRepository lpRepository) {

        this.voraussetzungRepository = voraussetzungRepository;
        this.fortschrittRepository = fortschrittRepository;
        this.lpRepository = lpRepository;
    }

    // Die Belegungssperre verwendet dieselbe Auswertung wie das Dashboard.
    @Transactional(readOnly = true)
    public void pruefeBelegung(Benutzerkonto user, Modul modul) {

        for (Voraussetzung v : ermittleVoraussetzungen(user, modul)) {

            if ("NV".equals(v.typ()) && !v.erfuellt()) {

                if (v.erforderlicheLp() != null) {

                    ablehnen(
                        "Du benötigst mindestens " + v.erforderlicheLp()
                        + " LP. Dir fehlen noch "
                        + (v.erforderlicheLp() - v.erreichteLp())
                        + " LP."
                    );

                } else {

                    ablehnen(
                        v.beschreibung()
                        + " muss zuerst bestanden werden."
                    );
                }
            }
        }
    }

    // Ermittelt alle gespeicherten Voraussetzungen eines Moduls.
    @Transactional(readOnly = true)
    public List<Voraussetzung> ermittleVoraussetzungen(
            Benutzerkonto user, Modul modul) {

        List<Fortschritt> fortschritte =
                fortschrittRepository.findAllForUser(user.getId());

        List<ModulVoraussetzung> voraussetzungen =
                voraussetzungRepository.findByModul_Id(modul.getId());

        List<ModulLpVoraussetzung> lpVoraussetzungen =
                lpRepository.findByModul_Id(modul.getId());

        return ermittleVoraussetzungen(
                user,
                modul,
                fortschritte,
                voraussetzungen,
                lpVoraussetzungen
        );
    }

        // Ermittelt tatsächlich bestandene Module ohne Doppelzählung.
        List<Modul> ermittleBestandeneModule(
        Benutzerkonto user,
        List<Fortschritt> fortschritte) {

                return fortschritte.stream()
                .filter(f -> f.getStatus() == FortschrittStatus.BESTANDEN)
                .map(Fortschritt::getModul)
                .filter(m -> m.getStudienordnung().getId()
                        .equals(user.getStudienordnung().getId())
                )
                .collect(Collectors.toMap(
                        Modul::getId,
                        m -> m,
                        (a, b) -> a
                ))
                .values()
                .stream()
                .toList();
        }

        // Wertet bereits geladene Fortschritte und Voraussetzungen aus.
        private List<Voraussetzung> ermittleVoraussetzungen(
                Benutzerkonto user,
                Modul modul,
                List<Fortschritt> fortschritte,
                List<ModulVoraussetzung> voraussetzungen,
                List<ModulLpVoraussetzung> lpVoraussetzungen)
        {

                // Bestandene Module der eigenen Studienordnung ermitteln.
                List<Modul> bestandeneModule = ermittleBestandeneModule(user, fortschritte);

                return werteVoraussetzungenAus(
                        modul,
                        bestandeneModule,
                        voraussetzungen,
                        lpVoraussetzungen
                );
        }

        // Gemeinsame Auswertung der NV-, EV- und LP-Regeln.
        private List<Voraussetzung> werteVoraussetzungenAus(
                Modul modul,
                List<Modul> bestandeneModule,
                List<ModulVoraussetzung> voraussetzungen,
                List<ModulLpVoraussetzung> lpVoraussetzungen
        ){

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
                        .anyMatch(m -> m.getId()
                                .equals(benoetigt.getId()));

                ergebnis.add(new Voraussetzung(
                        typ.name(),
                        benoetigt.getName()
                                + " (" + benoetigt.getNummer() + ")",
                        bestanden,
                        null,
                        null
                ));
            }
        }

        // Gespeicherte LP-Voraussetzungen berücksichtigen.
        pruefeLeistungspunkte(
                modul,
                bestandeneModule,
                lpVoraussetzungen,
                ergebnis
        );

        return ergebnis;
    }

    // Ermittelt die Voraussetzungen aller Dashboard-Module gemeinsam.
    @Transactional(readOnly = true)
    public Map<Long, List<Voraussetzung>> ermittleDashboardVoraussetzungen(
            Benutzerkonto user,
            List<Modul> module,
            List<Fortschritt> fortschritte) {
                List<Modul> bestandeneModule = ermittleBestandeneModule(user, fortschritte);
                return ermittleVoraussetzungenGebundelt(
                        user,
                        module,
                        modul -> bestandeneModule
                );
        }

        // Enthält die einmalig geladenen Regeln einer Studienordnung.
        record Planungsregeln(
        Map<Long, List<ModulVoraussetzung>> modulregeln,
        Map<Long, List<ModulLpVoraussetzung>> lpRegeln
        ) {
        }

        // Lädt alle NV-, EV- und LP-Regeln einer Studienordnung.
        Planungsregeln ladePlanungsregeln(Long studienordnungId) {
                Map<Long, List<ModulVoraussetzung>> modulregeln = voraussetzungRepository
                .findAllByStudienordnungId(studienordnungId)
                .stream()
                .collect(Collectors.groupingBy(
                v -> v.getModul().getId()
                ));

                Map<Long, List<ModulLpVoraussetzung>> lpRegeln = lpRepository
                .findAllByStudienordnungId(studienordnungId)
                .stream()
                .collect(Collectors.groupingBy(
                v -> v.getModul().getId()
                ));

                return new Planungsregeln(modulregeln, lpRegeln);
        }

        // Lädt und verarbeitet die Regeln einer Studienordnung gemeinsam.
        private Map<Long, List<Voraussetzung>> ermittleVoraussetzungenGebundelt(
                Benutzerkonto user,
                List<Modul> module,
                Function<Modul, List<Modul>> bestandeneModuleFuerModul)
        {
                Long studienordnungId =
                user.getStudienordnung().getId();

                // NV und EV nach Modul-ID gruppieren.
                Map<Long, List<ModulVoraussetzung>> voraussetzungenNachModul =
                voraussetzungRepository
                .findAllByStudienordnungId(studienordnungId)
                .stream()
                .collect(Collectors.groupingBy(
                        v -> v.getModul().getId()
                ));

                // LP-Regeln nach Modul-ID gruppieren.
                Map<Long, List<ModulLpVoraussetzung>> lpNachModul =
                lpRepository
                .findAllByStudienordnungId(studienordnungId)
                .stream()
                .collect(Collectors.groupingBy(
                        v -> v.getModul().getId()
                ));

                return module.stream()
                .collect(Collectors.toMap(
                        Modul::getId,
                        modul -> werteVoraussetzungenAus(
                                modul,
                                bestandeneModuleFuerModul.apply(modul),
                                voraussetzungenNachModul.getOrDefault(
                                        modul.getId(), List.of()
                                ),
                                lpNachModul.getOrDefault(
                                        modul.getId(), List.of()
                                )
                        )
                ));
        }

        // Bewertet Voraussetzungen anhand tatsächlicher und geplanter Leistungen.
        @Transactional(readOnly = true)
        public Map<Long, List<Voraussetzung>> ermittlePlanungsVoraussetzungen(
                Benutzerkonto user,
                List<Modul> module,
                Map<Long, List<Modul>> bestandeneModuleNachModul) {

                return ermittleVoraussetzungenGebundelt(
                        user,
                        module,
                        modul -> bestandeneModuleNachModul.get(
                                modul.getId()
                        )
                );
        }

    // Prüft die in der Datenbank gespeicherten LP-Voraussetzungen.
    private void pruefeLeistungspunkte(
            Modul modul,
            List<Modul> bestandeneModule,
            List<ModulLpVoraussetzung> lpVoraussetzungen,
            List<Voraussetzung> ergebnis) {

        // WP-Katalogeinträge nicht zusätzlich zu Pflicht-Slots zählen.
        // Das aktuell betrachtete Modul ebenfalls ausschließen.
        List<Modul> relevanteModule = bestandeneModule.stream()
                .filter(m -> !m.getNummer().matches("(?i)WP\\d+"))
                .filter(m -> !m.getId().equals(modul.getId()))
                .toList();

        int gesamtLp = relevanteModule.stream()
                .mapToInt(Modul::getEcts)
                .sum();

        // Jede gespeicherte LP-Regel dynamisch überprüfen.
        for (ModulLpVoraussetzung voraussetzung : lpVoraussetzungen) {

            int vorhandeneLp;

            if (voraussetzung.getBisSemester() == null) {

                vorhandeneLp = gesamtLp;

            } else {

                vorhandeneLp = lpBisSemester(
                        relevanteModule,
                        voraussetzung.getBisSemester()
                );
            }

            pruefeMindestLp(
                    vorhandeneLp,
                    voraussetzung.getMindestLp(),
                    ergebnis
            );
        }
    }

    // Berechnet bestandene LP bis zu einem bestimmten Semester.
    private int lpBisSemester(List<Modul> module, int semester) {

        return module.stream()
                .filter(m -> m.getSemester() <= semester)
                .mapToInt(Modul::getEcts)
                .sum();
    }

    // LP-Regel als notwendige Voraussetzung zurückgeben.
    private void pruefeMindestLp(
            int vorhanden,
            int erforderlich,
            List<Voraussetzung> ergebnis) {

        ergebnis.add(new Voraussetzung(
                "NV",
                "Mindestens " + erforderlich + " LP",
                vorhanden >= erforderlich,
                erforderlich,
                vorhanden
        ));
    }

    // Verhindert die Speicherung bei fehlenden Voraussetzungen.
    private void ablehnen(String nachricht) {

        throw new BelegungsregelException(
                "Belegung nicht möglich: " + nachricht
        );
    }
}
