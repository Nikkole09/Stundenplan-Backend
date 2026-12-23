package htw.projekt.stundenplan.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import htw.projekt.stundenplan.backend.dto.AdminModulVoraussetzungRequest;
import htw.projekt.stundenplan.backend.dto.AdminModulVoraussetzungResponse;
import htw.projekt.stundenplan.backend.service.AdminModulVoraussetzungService;
import jakarta.validation.Valid;

/**
 * REST-Controller zur Verwaltung von Modulvoraussetzungen
 * durch Administratoren.
 */
@RestController
@RequestMapping("/api/admin/modules/{modulId}/voraussetzungen")
public class AdminModulVoraussetzungController {

    private final AdminModulVoraussetzungService service;

    public AdminModulVoraussetzungController(
            AdminModulVoraussetzungService service) {
        this.service = service;
    }

    // Alle Voraussetzungen eines Moduls abrufen.
    @GetMapping
    public List<AdminModulVoraussetzungResponse> getVoraussetzungen(
            @PathVariable Long modulId) {

        return service.getVoraussetzungen(modulId);
    }

    // Neue NV-, EV- oder LP-Voraussetzung erstellen.
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AdminModulVoraussetzungResponse createVoraussetzung(
            @PathVariable Long modulId,
            @Valid @RequestBody AdminModulVoraussetzungRequest request) {

        return service.createVoraussetzung(modulId, request);
    }

    // Bestehende NV- oder EV-Voraussetzung bearbeiten.
    @PutMapping("/modul/{vorausgesetztesModulId}")
    public AdminModulVoraussetzungResponse updateModulVoraussetzung(
            @PathVariable Long modulId,
            @PathVariable Long vorausgesetztesModulId,
            @Valid @RequestBody AdminModulVoraussetzungRequest request) {

        return service.updateModulVoraussetzung(
                modulId,
                vorausgesetztesModulId,
                request
        );
    }

    // Bestehende LP-Voraussetzung bearbeiten.
    @PutMapping("/lp/{lpVoraussetzungId}")
    public AdminModulVoraussetzungResponse updateLpVoraussetzung(
            @PathVariable Long modulId,
            @PathVariable Long lpVoraussetzungId,
            @Valid @RequestBody AdminModulVoraussetzungRequest request) {

        return service.updateLpVoraussetzung(
                modulId,
                lpVoraussetzungId,
                request
        );
    }

    // Bestehende NV- oder EV-Voraussetzung entfernen.
    @DeleteMapping("/modul/{vorausgesetztesModulId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteModulVoraussetzung(
            @PathVariable Long modulId,
            @PathVariable Long vorausgesetztesModulId) {

        service.deleteModulVoraussetzung(
                modulId,
                vorausgesetztesModulId
        );
    }

    // Bestehende LP-Voraussetzung entfernen.
    @DeleteMapping("/lp/{lpVoraussetzungId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteLpVoraussetzung(
            @PathVariable Long modulId,
            @PathVariable Long lpVoraussetzungId) {

        service.deleteLpVoraussetzung(
                modulId,
                lpVoraussetzungId
        );
    }
}