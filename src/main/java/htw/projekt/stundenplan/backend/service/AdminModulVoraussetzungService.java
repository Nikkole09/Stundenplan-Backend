package htw.projekt.stundenplan.backend.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import htw.projekt.stundenplan.backend.dto.AdminModulVoraussetzungRequest;
import htw.projekt.stundenplan.backend.dto.AdminModulVoraussetzungResponse;
import htw.projekt.stundenplan.backend.entity.Modul;
import htw.projekt.stundenplan.backend.entity.ModulLpVoraussetzung;
import htw.projekt.stundenplan.backend.entity.ModulVoraussetzung;
import htw.projekt.stundenplan.backend.entity.ModulVoraussetzungId;
import htw.projekt.stundenplan.backend.enums.VoraussetzungTyp;
import htw.projekt.stundenplan.backend.repository.ModulLpVoraussetzungRepository;
import htw.projekt.stundenplan.backend.repository.ModulRepository;
import htw.projekt.stundenplan.backend.repository.ModulVoraussetzungRepository;

/**
 * Service zur Verwaltung von NV-, EV- und LP-Voraussetzungen.
 */
@Service
@Transactional
public class AdminModulVoraussetzungService {

    private final ModulRepository modulRepository;
    private final ModulVoraussetzungRepository voraussetzungRepository;
    private final ModulLpVoraussetzungRepository lpRepository;

    public AdminModulVoraussetzungService(
            ModulRepository modulRepository,
            ModulVoraussetzungRepository voraussetzungRepository,
            ModulLpVoraussetzungRepository lpRepository) {

        this.modulRepository = modulRepository;
        this.voraussetzungRepository = voraussetzungRepository;
        this.lpRepository = lpRepository;
    }

    // ==================== Voraussetzungen abrufen ====================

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

    public AdminModulVoraussetzungResponse createVoraussetzung(
            Long modulId,
            AdminModulVoraussetzungRequest request) {

        Modul modul = findModul(modulId);

        validiereRequest(request);

        // LP-Voraussetzung erstellen.
        if ("LP".equals(request.voraussetzungTyp())) {

            pruefeLpDuplikat(modulId, request, null);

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
                modul, vorausgesetztesModul, typ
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

    // ==================== NV und EV bearbeiten ====================

    public AdminModulVoraussetzungResponse updateModulVoraussetzung(
            Long modulId,
            Long vorausgesetztesModulId,
            AdminModulVoraussetzungRequest request) {

        Modul modul = findModul(modulId);

        ModulVoraussetzung bisherigeVoraussetzung =
                findModulVoraussetzung(
                        modulId, vorausgesetztesModulId
                );

        validiereRequest(request);

        // Wechsel zwischen Modul- und LP-Voraussetzung.
        if ("LP".equals(request.voraussetzungTyp())) {

            voraussetzungRepository.delete(bisherigeVoraussetzung);

            return createVoraussetzung(modulId, request);
        }

        Modul neuesVorausgesetztesModul =
                findModul(request.vorausgesetztesModulId());

        VoraussetzungTyp typ =
                VoraussetzungTyp.valueOf(request.voraussetzungTyp());

        validiereModulabhaengigkeit(
                modul, neuesVorausgesetztesModul, typ
        );

        // Nur den Voraussetzungstyp ändern.
        if (Objects.equals(
                vorausgesetztesModulId,
                neuesVorausgesetztesModul.getId())) {

            bisherigeVoraussetzung.setVoraussetzungTyp(typ);

            return toResponse(
                    voraussetzungRepository.save(
                            bisherigeVoraussetzung
                    )
            );
        }

        // Änderung des vorausgesetzten Moduls.
        if (voraussetzungRepository
                .existsByModul_IdAndVorausgesetztesModul_Id(
                        modulId,
                        neuesVorausgesetztesModul.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Diese Modulvoraussetzung existiert bereits."
            );
        }

        voraussetzungRepository.delete(bisherigeVoraussetzung);

        ModulVoraussetzung neueVoraussetzung =
                new ModulVoraussetzung(
                        modul,
                        neuesVorausgesetztesModul,
                        typ
                );

        return toResponse(
                voraussetzungRepository.save(neueVoraussetzung)
        );
    }

    // ==================== LP bearbeiten ====================

    public AdminModulVoraussetzungResponse updateLpVoraussetzung(
            Long modulId,
            Long lpVoraussetzungId,
            AdminModulVoraussetzungRequest request) {

        findModul(modulId);

        ModulLpVoraussetzung voraussetzung =
                findLpVoraussetzung(modulId, lpVoraussetzungId);

        validiereRequest(request);

        // Wechsel von LP zu NV oder EV.
        if (!"LP".equals(request.voraussetzungTyp())) {

            lpRepository.delete(voraussetzung);

            return createVoraussetzung(modulId, request);
        }

        pruefeLpDuplikat(
                modulId, request, lpVoraussetzungId
        );

        voraussetzung.setMindestLp(request.mindestLp());
        voraussetzung.setBisSemester(request.bisSemester());

        return toResponse(lpRepository.save(voraussetzung));
    }

    // ==================== Voraussetzungen entfernen ====================

    public void deleteModulVoraussetzung(
            Long modulId,
            Long vorausgesetztesModulId) {

        ModulVoraussetzung voraussetzung =
                findModulVoraussetzung(
                        modulId, vorausgesetztesModulId
                );

        voraussetzungRepository.delete(voraussetzung);
    }

    public void deleteLpVoraussetzung(
            Long modulId,
            Long lpVoraussetzungId) {

        ModulLpVoraussetzung voraussetzung =
                findLpVoraussetzung(modulId, lpVoraussetzungId);

        lpRepository.delete(voraussetzung);
    }

    // ==================== Eingaben validieren ====================

    private void validiereRequest(
            AdminModulVoraussetzungRequest request) {

        if (request == null
                || request.voraussetzungTyp() == null
                || !Set.of("NV", "EV", "LP")
                        .contains(request.voraussetzungTyp())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Ungültiger Voraussetzungstyp."
            );
        }

        if ("LP".equals(request.voraussetzungTyp())) {

            if (request.mindestLp() == null
                    || request.mindestLp() <= 0) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Die erforderlichen LP müssen positiv sein."
                );
            }

            if (request.vorausgesetztesModulId() != null) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "LP-Voraussetzungen dürfen keine Modul-ID enthalten."
                );
            }

            if (request.bisSemester() != null
                    && request.bisSemester() <= 0) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Die Semestergrenze muss positiv sein."
                );
            }

        } else {

            if (request.vorausgesetztesModulId() == null
                    || request.vorausgesetztesModulId() <= 0) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Ein vorausgesetztes Modul ist erforderlich."
                );
            }

            if (request.mindestLp() != null
                    || request.bisSemester() != null) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "NV und EV dürfen keine LP-Angaben enthalten."
                );
            }
        }
    }

    // ==================== Modulabhängigkeiten validieren ====================

    private void validiereModulabhaengigkeit(
            Modul modul,
            Modul vorausgesetztesModul,
            VoraussetzungTyp typ) {

        // Ein Modul darf nicht von sich selbst abhängig sein.
        if (Objects.equals(
                modul.getId(),
                vorausgesetztesModul.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Ein Modul darf nicht von sich selbst abhängig sein."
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
        if (typ == VoraussetzungTyp.NV
                && hatAbhaengigkeit(
                        vorausgesetztesModul.getId(),
                        modul.getId(),
                        new HashSet<>())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Diese Voraussetzung erzeugt eine zyklische Modulabhängigkeit."
            );
        }
    }

    // Prüft direkte und indirekte NV-Abhängigkeiten.
    private boolean hatAbhaengigkeit(
            Long aktuellesModulId,
            Long zielModulId,
            Set<Long> besuchteModule) {

        if (Objects.equals(aktuellesModulId, zielModulId)) {
            return true;
        }

        if (!besuchteModule.add(aktuellesModulId)) {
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
                    zielModulId,
                    besuchteModule)) {

                return true;
            }
        }

        return false;
    }

    // ==================== Doppelte LP-Voraussetzungen ====================

    private void pruefeLpDuplikat(
            Long modulId,
            AdminModulVoraussetzungRequest request,
            Long ignorierteId) {

        boolean doppelt = lpRepository.findByModul_Id(modulId)
                .stream()
                .filter(v -> !Objects.equals(
                        v.getId(), ignorierteId
                ))
                .anyMatch(v ->
                        Objects.equals(
                                v.getMindestLp(),
                                request.mindestLp()
                        )
                        && Objects.equals(
                                v.getBisSemester(),
                                request.bisSemester()
                        )
                );

        if (doppelt) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Diese LP-Voraussetzung existiert bereits."
            );
        }
    }

    // ==================== Hilfsmethoden ====================

    private Modul findModul(Long modulId) {

        return modulRepository.findById(modulId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Das Modul wurde nicht gefunden."
                ));
    }

    private ModulVoraussetzung findModulVoraussetzung(
            Long modulId,
            Long vorausgesetztesModulId) {

        ModulVoraussetzungId id =
                new ModulVoraussetzungId(
                        modulId, vorausgesetztesModulId
                );

        return voraussetzungRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Die Modulvoraussetzung wurde nicht gefunden."
                ));
    }

    private ModulLpVoraussetzung findLpVoraussetzung(
            Long modulId,
            Long lpVoraussetzungId) {

        return lpRepository.findById(lpVoraussetzungId)
                .filter(v -> Objects.equals(
                        v.getModul().getId(), modulId
                ))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Die LP-Voraussetzung wurde nicht gefunden."
                ));
    }

    // ==================== Response-DTOs ====================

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