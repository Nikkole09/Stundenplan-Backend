
package htw.projekt.stundenplan.backend.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import htw.projekt.stundenplan.backend.dto.AdminModulRequest;
import htw.projekt.stundenplan.backend.dto.AdminModulResponse;
import htw.projekt.stundenplan.backend.dto.AdminModulVoraussetzungRequest;
import htw.projekt.stundenplan.backend.dto.AdminModulVoraussetzungResponse;
import htw.projekt.stundenplan.backend.entity.Modul;
import htw.projekt.stundenplan.backend.entity.ModulLpVoraussetzung;
import htw.projekt.stundenplan.backend.entity.ModulVoraussetzung;
import htw.projekt.stundenplan.backend.entity.ModulVoraussetzungId;
import htw.projekt.stundenplan.backend.entity.Studienordnung;
import htw.projekt.stundenplan.backend.enums.VoraussetzungTyp;
import htw.projekt.stundenplan.backend.repository.ModulLpVoraussetzungRepository;
import htw.projekt.stundenplan.backend.repository.ModulRepository;
import htw.projekt.stundenplan.backend.repository.ModulVoraussetzungRepository;
import htw.projekt.stundenplan.backend.repository.StudienordnungRepository;

/**
 * Service zur Verwaltung von Modulen und Modulvoraussetzungen.
 */
@Service
@Transactional
public class AdminModulService {

    private final ModulRepository modulRepository;
    private final StudienordnungRepository studienordnungRepository;
    private final ModulVoraussetzungRepository voraussetzungRepository;
    private final ModulLpVoraussetzungRepository lpRepository;

    public AdminModulService(
            ModulRepository modulRepository,
            StudienordnungRepository studienordnungRepository,
            ModulVoraussetzungRepository voraussetzungRepository,
            ModulLpVoraussetzungRepository lpRepository) {

        this.modulRepository = modulRepository;
        this.studienordnungRepository = studienordnungRepository;
        this.voraussetzungRepository = voraussetzungRepository;
        this.lpRepository = lpRepository;
    }

    // ==================== Modulverwaltung ====================

    /**
     * Erstellt ein neues Modul.
     */
    public AdminModulResponse createModule(AdminModulRequest request) {

        Studienordnung studienordnung =
                findStudienordnung(request.studienordnungId());

        // Doppelte Modulnummer innerhalb derselben StuPO verhindern.
        if (modulRepository.existsByStudienordnungIdAndNummer(
                request.studienordnungId(), request.nummer())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Die Modulnummer existiert bereits in dieser Studienordnung."
            );
        }

        Modul modul = new Modul(
                studienordnung,
                request.nummer(),
                request.name(),
                request.semester(),
                request.modulTyp(),
                request.ects()
        );

        // Angebotssemester des neuen Moduls setzen.
        modul.setAngebotssemester(request.angebotssemester());

        return toResponse(modulRepository.save(modul));
    }
/**
 * Löscht ein Modul, sofern keine Abhängigkeiten bestehen.
 */
public void deleteModule(Long id) {

    // Prüft, ob das Modul existiert.
    Modul modul = findModul(id);

    // Verhindert das Löschen eines verwendeten Moduls.
    if (modulRepository.hatAbhaengigkeiten(id)) {
        throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Das Modul kann nicht gelöscht werden, "
                + "da noch Abhängigkeiten bestehen."
        );
    }

    try {
        modulRepository.delete(modul);
        modulRepository.flush();

    } catch (DataIntegrityViolationException fehler) {
        throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Das Modul kann aufgrund bestehender "
                + "Datenbankverknüpfungen nicht gelöscht werden.",
                fehler
        );
    }
}

    /**
     * Bearbeitet ein vorhandenes Modul.
     */
    public AdminModulResponse updateModule(
            Long id, AdminModulRequest request) {

        Modul modul = findModul(id);

        Studienordnung studienordnung =
                findStudienordnung(request.studienordnungId());

        // Andere Module mit derselben Nummer überprüfen.
        if (modulRepository.existsByStudienordnungIdAndNummerAndIdNot(
                request.studienordnungId(), request.nummer(), id)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Die Modulnummer existiert bereits in dieser Studienordnung."
            );
        }

        // Vorhandene Moduldaten aktualisieren.
        modul.setStudienordnung(studienordnung);
        modul.setNummer(request.nummer());
        modul.setName(request.name());
        modul.setSemester(request.semester());
        modul.setModulTyp(request.modulTyp());
        modul.setEcts(request.ects());
        modul.setAngebotssemester(request.angebotssemester());

        return toResponse(modulRepository.save(modul));
    }

    // ==================== Voraussetzungen abrufen ====================

    /**
     * Gibt alle NV-, EV- und LP-Voraussetzungen eines Moduls zurück.
     */
    @Transactional(readOnly = true)
    public List<AdminModulVoraussetzungResponse> getVoraussetzungen(
            Long modulId) {

        findModul(modulId);

        List<AdminModulVoraussetzungResponse> ergebnis =
                new ArrayList<>();

        voraussetzungRepository.findByModul_Id(modulId)
                .forEach(v -> ergebnis.add(toResponse(v)));

        lpRepository.findByModul_Id(modulId)
                .forEach(v -> ergebnis.add(toResponse(v)));

        return ergebnis;
    }

    // ==================== Voraussetzungen erstellen ====================

    /**
     * Erstellt eine neue NV-, EV- oder LP-Voraussetzung.
     */
    public AdminModulVoraussetzungResponse createVoraussetzung(
            Long modulId,
            AdminModulVoraussetzungRequest request) {

        Modul modul = findModul(modulId);

        validiereRequest(request);

        // LP-Voraussetzung erstellen.
        if ("LP".equals(request.voraussetzungTyp())) {

            pruefeLpDuplikat(
                    modulId,
                    request.mindestLp(),
                    request.bisSemester(),
                    null
            );

            ModulLpVoraussetzung voraussetzung =
                    new ModulLpVoraussetzung(
                            modul,
                            request.mindestLp(),
                            request.bisSemester()
                    );

            return toResponse(lpRepository.save(voraussetzung));
        }

        // NV- oder EV-Voraussetzung erstellen.
        Modul vorausgesetztesModul =
                findModul(request.vorausgesetztesModulId());

        VoraussetzungTyp typ =
                VoraussetzungTyp.valueOf(request.voraussetzungTyp());

        validiereModulabhaengigkeit(
                modul,
                vorausgesetztesModul,
                typ
        );

        if (voraussetzungRepository
                .existsByModul_IdAndVorausgesetztesModul_Id(
                        modulId, vorausgesetztesModul.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Diese Modulvoraussetzung existiert bereits."
            );
        }

        ModulVoraussetzung voraussetzung =
                new ModulVoraussetzung(
                        modul,
                        vorausgesetztesModul,
                        typ
                );

        return toResponse(
                voraussetzungRepository.save(voraussetzung)
        );
    }

    // ==================== Voraussetzungen bearbeiten ====================

    /**
     * Bearbeitet eine vorhandene NV- oder EV-Voraussetzung.
     */
    public AdminModulVoraussetzungResponse updateModulVoraussetzung(
            Long modulId,
            Long vorausgesetztesModulId,
            AdminModulVoraussetzungRequest request) {

        ModulVoraussetzung vorhanden =
                findModulVoraussetzung(
                        modulId,
                        vorausgesetztesModulId
                );

        validiereRequest(request);

        // Wechsel von NV oder EV zu LP.
        if ("LP".equals(request.voraussetzungTyp())) {

            voraussetzungRepository.delete(vorhanden);

            return createVoraussetzung(modulId, request);
        }

        Modul modul = findModul(modulId);

        Modul neuesVorausgesetztesModul =
                findModul(request.vorausgesetztesModulId());

        VoraussetzungTyp neuerTyp =
                VoraussetzungTyp.valueOf(request.voraussetzungTyp());

        validiereModulabhaengigkeit(
                modul,
                neuesVorausgesetztesModul,
                neuerTyp
        );

        // Nur den Voraussetzungstyp ändern.
        if (Objects.equals(
                vorausgesetztesModulId,
                neuesVorausgesetztesModul.getId())) {

            vorhanden.setVoraussetzungTyp(neuerTyp);

            return toResponse(
                    voraussetzungRepository.save(vorhanden)
            );
        }

        // Doppelte Modulvoraussetzungen verhindern.
        if (voraussetzungRepository
                .existsByModul_IdAndVorausgesetztesModul_Id(
                        modulId,
                        neuesVorausgesetztesModul.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Diese Modulvoraussetzung existiert bereits."
            );
        }

        // Alte Beziehung durch die neue Beziehung ersetzen.
        voraussetzungRepository.delete(vorhanden);

        ModulVoraussetzung neueVoraussetzung =
                new ModulVoraussetzung(
                        modul,
                        neuesVorausgesetztesModul,
                        neuerTyp
                );

        return toResponse(
                voraussetzungRepository.save(neueVoraussetzung)
        );
    }

    /**
     * Bearbeitet eine vorhandene LP-Voraussetzung.
     */
    public AdminModulVoraussetzungResponse updateLpVoraussetzung(
            Long modulId,
            Long lpVoraussetzungId,
            AdminModulVoraussetzungRequest request) {

        ModulLpVoraussetzung vorhanden =
                findLpVoraussetzung(modulId, lpVoraussetzungId);

        validiereRequest(request);

        // Wechsel von LP zu NV oder EV.
        if (!"LP".equals(request.voraussetzungTyp())) {

            lpRepository.delete(vorhanden);

            return createVoraussetzung(modulId, request);
        }

        pruefeLpDuplikat(
                modulId,
                request.mindestLp(),
                request.bisSemester(),
                lpVoraussetzungId
        );

        vorhanden.setMindestLp(request.mindestLp());
        vorhanden.setBisSemester(request.bisSemester());

        return toResponse(lpRepository.save(vorhanden));
    }

    // ==================== Voraussetzungen entfernen ====================

    /**
     * Entfernt eine vorhandene NV- oder EV-Voraussetzung.
     */
    public void deleteModulVoraussetzung(
            Long modulId,
            Long vorausgesetztesModulId) {

        ModulVoraussetzung voraussetzung =
                findModulVoraussetzung(
                        modulId,
                        vorausgesetztesModulId
                );

        voraussetzungRepository.delete(voraussetzung);
    }

    /**
     * Entfernt eine vorhandene LP-Voraussetzung.
     */
    public void deleteLpVoraussetzung(
            Long modulId,
            Long lpVoraussetzungId) {

        ModulLpVoraussetzung voraussetzung =
                findLpVoraussetzung(
                        modulId,
                        lpVoraussetzungId
                );

        lpRepository.delete(voraussetzung);
    }

    // ==================== Validierung ====================

    /**
     * Überprüft die Eingaben abhängig vom Voraussetzungstyp.
     */
    private void validiereRequest(
            AdminModulVoraussetzungRequest request) {

        String typ = request.voraussetzungTyp();

        if (typ == null ||
                !Set.of("NV", "EV", "LP").contains(typ)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Erlaubte Voraussetzungstypen sind NV, EV und LP."
            );
        }

        if ("LP".equals(typ)) {

            if (request.mindestLp() == null ||
                    request.mindestLp() <= 0) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Die erforderlichen Leistungspunkte müssen größer als 0 sein."
                );
            }

            if (request.vorausgesetztesModulId() != null) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Eine LP-Voraussetzung darf kein vorausgesetztes Modul enthalten."
                );
            }

            if (request.bisSemester() != null &&
                    request.bisSemester() <= 0) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Die Semestergrenze muss größer als 0 sein."
                );
            }

        } else {

            if (request.vorausgesetztesModulId() == null ||
                    request.vorausgesetztesModulId() <= 0) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Für NV und EV muss ein Modul ausgewählt werden."
                );
            }

            if (request.mindestLp() != null ||
                    request.bisSemester() != null) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "NV und EV dürfen keine LP-Angaben enthalten."
                );
            }
        }
    }

    /**
     * Verhindert unzulässige Modulabhängigkeiten.
     */
    private void validiereModulabhaengigkeit(
            Modul modul,
            Modul vorausgesetztesModul,
            VoraussetzungTyp typ) {

        // Ein Modul darf sich nicht selbst voraussetzen.
        if (Objects.equals(
                modul.getId(),
                vorausgesetztesModul.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Ein Modul darf sich nicht selbst voraussetzen."
            );
        }

        // Beide Module müssen derselben StuPO angehören.
        if (!Objects.equals(
                modul.getStudienordnung().getId(),
                vorausgesetztesModul.getStudienordnung().getId())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Beide Module müssen derselben Studienordnung angehören."
            );
        }

        // Zyklische notwendige Voraussetzungen verhindern.
        if (typ == VoraussetzungTyp.NV &&
                hatAbhaengigkeit(
                        vorausgesetztesModul.getId(),
                        modul.getId(),
                        new HashSet<>())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Die Voraussetzung würde eine zyklische Modulabhängigkeit erzeugen."
            );
        }
    }

    /**
     * Prüft rekursiv, ob eine notwendige Abhängigkeit besteht.
     */
    private boolean hatAbhaengigkeit(
            Long aktuellesModulId,
            Long gesuchtesModulId,
            Set<Long> besucht) {

        if (Objects.equals(
                aktuellesModulId,
                gesuchtesModulId)) {

            return true;
        }

        if (!besucht.add(aktuellesModulId)) {
            return false;
        }

        List<ModulVoraussetzung> voraussetzungen =
                voraussetzungRepository
                        .findByModul_IdAndVoraussetzungTyp(
                                aktuellesModulId,
                                VoraussetzungTyp.NV
                        );

        for (ModulVoraussetzung voraussetzung : voraussetzungen) {

            if (hatAbhaengigkeit(
                    voraussetzung.getVorausgesetztesModul().getId(),
                    gesuchtesModulId,
                    besucht)) {

                return true;
            }
        }

        return false;
    }

    /**
     * Verhindert identische LP-Voraussetzungen.
     */
    private void pruefeLpDuplikat(
            Long modulId,
            Integer mindestLp,
            Integer bisSemester,
            Long ausgenommeneId) {

        boolean vorhanden = lpRepository.findByModul_Id(modulId)
                .stream()
                .filter(v -> !Objects.equals(
                        v.getId(), ausgenommeneId))
                .anyMatch(v ->
                        Objects.equals(v.getMindestLp(), mindestLp)
                        && Objects.equals(v.getBisSemester(), bisSemester)
                );

        if (vorhanden) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Diese LP-Voraussetzung existiert bereits."
            );
        }
    }

    // ==================== Hilfsmethoden ====================

    /**
     * Überprüft, ob das Modul existiert.
     */
    private Modul findModul(Long id) {

        return modulRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Das Modul wurde nicht gefunden."
                ));
    }

    /**
     * Überprüft, ob die Studienordnung existiert.
     */
    private Studienordnung findStudienordnung(Long id) {

        return studienordnungRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Die Studienordnung wurde nicht gefunden."
                ));
    }

    /**
     * Sucht eine vorhandene NV- oder EV-Voraussetzung.
     */
    private ModulVoraussetzung findModulVoraussetzung(
            Long modulId,
            Long vorausgesetztesModulId) {

        ModulVoraussetzungId id =
                new ModulVoraussetzungId(
                        modulId,
                        vorausgesetztesModulId
                );

        return voraussetzungRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Die Modulvoraussetzung wurde nicht gefunden."
                ));
    }

    /**
     * Sucht eine LP-Voraussetzung des angegebenen Moduls.
     */
    private ModulLpVoraussetzung findLpVoraussetzung(
            Long modulId,
            Long lpVoraussetzungId) {

        return lpRepository.findById(lpVoraussetzungId)
                .filter(v -> Objects.equals(
                        v.getModul().getId(), modulId))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Die LP-Voraussetzung wurde nicht gefunden."
                ));
    }

    // ==================== Response-DTOs ====================

    /**
     * Wandelt ein Modul in ein Response-DTO um.
     */
    private AdminModulResponse toResponse(Modul modul) {

        return new AdminModulResponse(
                modul.getId(),
                modul.getNummer(),
                modul.getName(),
                modul.getSemester(),
                modul.getModulTyp(),
                modul.getEcts(),
                modul.getStudienordnung().getId(),
                modul.getStudienordnung().getKennung(),
                modul.getAngebotssemester()
        );
    }

    /**
     * Wandelt eine NV- oder EV-Voraussetzung in ein Response-DTO um.
     */
    private AdminModulVoraussetzungResponse toResponse(
            ModulVoraussetzung voraussetzung) {

        Modul vorausgesetztesModul =
                voraussetzung.getVorausgesetztesModul();

        return new AdminModulVoraussetzungResponse(
                null,
                voraussetzung.getModul().getId(),
                voraussetzung.getVoraussetzungTyp().name(),
                vorausgesetztesModul.getId(),
                vorausgesetztesModul.getNummer(),
                vorausgesetztesModul.getName(),
                null,
                null
        );
    }

    /**
     * Wandelt eine LP-Voraussetzung in ein Response-DTO um.
     */
    private AdminModulVoraussetzungResponse toResponse(
            ModulLpVoraussetzung voraussetzung) {

        return new AdminModulVoraussetzungResponse(
                voraussetzung.getId(),
                voraussetzung.getModul().getId(),
                "LP",
                null,
                null,
                null,
                voraussetzung.getMindestLp(),
                voraussetzung.getBisSemester()
        );
    }
}
