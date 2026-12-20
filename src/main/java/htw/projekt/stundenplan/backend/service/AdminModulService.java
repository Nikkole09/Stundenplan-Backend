package htw.projekt.stundenplan.backend.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import htw.projekt.stundenplan.backend.dto.AdminModulRequest;
import htw.projekt.stundenplan.backend.dto.AdminModulResponse;
import htw.projekt.stundenplan.backend.entity.Modul;
import htw.projekt.stundenplan.backend.entity.Studienordnung;
import htw.projekt.stundenplan.backend.repository.ModulRepository;
import htw.projekt.stundenplan.backend.repository.StudienordnungRepository;

/**
 * Service zum Erstellen und Bearbeiten von Modulen.
 */
@Service
@Transactional
public class AdminModulService {

    private final ModulRepository modulRepository;
    private final StudienordnungRepository studienordnungRepository;

    public AdminModulService(
            ModulRepository modulRepository,
            StudienordnungRepository studienordnungRepository) {

        this.modulRepository = modulRepository;
        this.studienordnungRepository = studienordnungRepository;
    }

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

return toResponse(modulRepository.save(modul)); }

    /**
     * Bearbeitet ein vorhandenes Modul.
     */
    public AdminModulResponse updateModule(
            Long id, AdminModulRequest request) {

        Modul modul = modulRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Das Modul wurde nicht gefunden."
                ));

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
     * Wandelt das gespeicherte Modul in ein Response-DTO um.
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
}