package htw.projekt.stundenplan.backend.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import htw.projekt.stundenplan.backend.dto.ModulStatistikDTO;
import htw.projekt.stundenplan.backend.entity.Fortschritt;
import htw.projekt.stundenplan.backend.entity.Modul;
import htw.projekt.stundenplan.backend.enums.FortschrittStatus;
import htw.projekt.stundenplan.backend.enums.Rolle;
import htw.projekt.stundenplan.backend.repository.FortschrittRepository;
import htw.projekt.stundenplan.backend.repository.ModulRepository;
import htw.projekt.stundenplan.backend.repository.StudienordnungRepository;

@Service
public class ModulStatistikService {

    private final ModulRepository modulRepository;
    private final FortschrittRepository fortschrittRepository;
    private final StudienordnungRepository studienordnungRepository;

    public ModulStatistikService(
            ModulRepository modulRepository,
            FortschrittRepository fortschrittRepository,
            StudienordnungRepository studienordnungRepository) {

        this.modulRepository = modulRepository;
        this.fortschrittRepository = fortschrittRepository;
        this.studienordnungRepository = studienordnungRepository;
    }

    @Transactional(readOnly = true)
    public List<ModulStatistikDTO> getModulstatistik(
            Long studienordnungId,
            Integer semester) {

        // ausgewählte Studienordnung wird geprüft
        if (studienordnungId == null || studienordnungId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Bitte eine gültige Studienordnung auswählen."
            );
        }

        // nur die ersten 3 Semester werden berücksichtigt
        if (semester != null && (semester < 1 || semester > 3)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Das Fachsemester muss zwischen 1 und 3 liegen."
            );
        }

        if (!studienordnungRepository.existsById(studienordnungId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Die Studienordnung wurde nicht gefunden."
            );
        }

        // Ladet Module nach Semster und wird nach Nummer sortiert
        List<Modul> module = modulRepository
                .findByStudienordnungIdOrderBySemesterAscNummerAsc(
                        studienordnungId);

        // hier werden die bestandenen Kurse der Studierenden eingtragen
        List<Fortschritt> bestandene = fortschrittRepository
                .findFuerModulstatistik(
                        studienordnungId,
                        Rolle.ROLE_STUDENT,
                        FortschrittStatus.BESTANDEN);

        List<ModulStatistikDTO> ergebnis = new ArrayList<>();

        for (Modul modul : module) {
            Integer fachsemester = modul.getSemester();

            if (fachsemester == null
                    || fachsemester < 1
                    || fachsemester > 3) {
                continue;
            }

            if (semester != null && !semester.equals(fachsemester)) {
                continue;
            }

            long anzahlBestanden = 0;
            long anzahlNoten = 0;
            BigDecimal notensumme = BigDecimal.ZERO;

            // Zählt bestandene Einträge und vorhandene Noten
            for (Fortschritt eintrag : bestandene) {
                if (eintrag.getModul().getId().equals(modul.getId())) {
                    anzahlBestanden++;

                    if (eintrag.getNote() != null) {
                        notensumme = notensumme.add(eintrag.getNote());
                        anzahlNoten++;
                    }
                }
            }

            // hier wird der Durchschnitt  auf eine Nachkomma Stelle aufgerundet
            BigDecimal durchschnitt = null;

            if (anzahlNoten >= 2) {
                durchschnitt = notensumme.divide(
                        BigDecimal.valueOf(anzahlNoten),
                        1,
                        RoundingMode.HALF_UP);
            }

            ergebnis.add(new ModulStatistikDTO(
                    modul.getNummer(),
                    modul.getName(),
                    fachsemester,
                    anzahlBestanden,
                    durchschnitt));
        }

        return ergebnis;
    }
}