package htw.projekt.stundenplan.backend.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import htw.projekt.stundenplan.backend.dto.AdminModulRequest;
import htw.projekt.stundenplan.backend.dto.AdminModulResponse;
import htw.projekt.stundenplan.backend.dto.AdminModulVoraussetzungRequest;
import htw.projekt.stundenplan.backend.dto.AdminModulVoraussetzungResponse;
import htw.projekt.stundenplan.backend.repository.ModulRepository;
import htw.projekt.stundenplan.backend.service.AdminModulService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * REST-Controller für die administrative Modulverwaltung
 * einschließlich der Modulvoraussetzungen.
 */
@RestController
@RequestMapping("/api/admin/modules")
@Tag(
        name = "Admin-Modulverwaltung",
        description = "Endpunkte zur Modulverwaltung durch Administratoren"
)
@SecurityRequirement(name = "bearerAuth")
public class AdminModulController {

    private final ModulRepository modulRepository;
    private final AdminModulService adminModulService;

    public AdminModulController(
            ModulRepository modulRepository,
            AdminModulService adminModulService) {

        this.modulRepository = modulRepository;
        this.adminModulService = adminModulService;
    }

    // ==================== Modulverwaltung ====================

    /**
     * Gibt alle vorhandenen Module zurück.
     */
    @Operation(
            summary = "Alle Module abrufen",
            description = "Gibt alle Module für berechtigte Administratoren zurück."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200",
                    description = "Module erfolgreich abgerufen"),
            @ApiResponse(responseCode = "401",
                    description = "Nicht authentifiziert"),
            @ApiResponse(responseCode = "403",
                    description = "Keine Administratorberechtigung")
    })
    @GetMapping
    public ResponseEntity<List<AdminModulResponse>> getAllModules() {

        List<AdminModulResponse> module =
                modulRepository.findAllAdminModules();

        return ResponseEntity.ok(module);
    }

    /**
     * Erstellt ein neues Modul.
     */
    @Operation(summary = "Neues Modul erstellen")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201",
                    description = "Modul erstellt"),
            @ApiResponse(responseCode = "400",
                    description = "Ungültige Eingabedaten"),
            @ApiResponse(responseCode = "401",
                    description = "Nicht authentifiziert"),
            @ApiResponse(responseCode = "403",
                    description = "Keine Administratorberechtigung"),
            @ApiResponse(responseCode = "404",
                    description = "Studienordnung nicht gefunden"),
            @ApiResponse(responseCode = "409",
                    description = "Modulnummer bereits vorhanden")
    })
    @PostMapping
    public ResponseEntity<AdminModulResponse> createModule(
            @Valid @RequestBody AdminModulRequest request) {

        AdminModulResponse response =
                adminModulService.createModule(request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(response);
    }

    /**
     * Bearbeitet ein vorhandenes Modul anhand seiner ID.
     */
    @Operation(summary = "Vorhandenes Modul bearbeiten")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200",
                    description = "Modul aktualisiert"),
            @ApiResponse(responseCode = "400",
                    description = "Ungültige Eingabedaten"),
            @ApiResponse(responseCode = "401",
                    description = "Nicht authentifiziert"),
            @ApiResponse(responseCode = "403",
                    description = "Keine Administratorberechtigung"),
            @ApiResponse(responseCode = "404",
                    description = "Modul oder Studienordnung nicht gefunden"),
            @ApiResponse(responseCode = "409",
                    description = "Modulnummer bereits vorhanden")
    })
    @PutMapping("/{id}")
    public ResponseEntity<AdminModulResponse> updateModule(
            @PathVariable("id") Long id,
            @Valid @RequestBody AdminModulRequest request) {

        return ResponseEntity.ok(
                adminModulService.updateModule(id, request)
        );
    }

    /**
     * Löscht ein vorhandenes Modul anhand seiner ID,
     * sofern keine bestehenden Abhängigkeiten vorliegen.
     *
     * @param id ID des zu löschenden Moduls
     * @return HTTP-Status 204 bei erfolgreicher Löschung
     */
    @Operation(
            summary = "Vorhandenes Modul sicher löschen",
            description = "Löscht ein Modul, sofern keine "
                    + "Studienleistungen, Studienplaneinträge, "
                    + "Modulvoraussetzungen oder weiteren "
                    + "blockierenden Verknüpfungen bestehen. "
                    + "Nur Administratoren dürfen diesen Endpunkt aufrufen."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204",
                    description = "Modul erfolgreich gelöscht"),
            @ApiResponse(responseCode = "401",
                    description = "Nicht authentifiziert"),
            @ApiResponse(responseCode = "403",
                    description = "Keine Administratorberechtigung"),
            @ApiResponse(responseCode = "404",
                    description = "Modul nicht gefunden"),
            @ApiResponse(responseCode = "409",
                    description = "Modul besitzt bestehende Abhängigkeiten")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteModule(
            @PathVariable("id") Long id) {

        // Modul nur löschen, wenn keine Abhängigkeiten bestehen.
        adminModulService.deleteModule(id);

        // Erfolgreiche Löschung ohne Antwortinhalt zurückgeben.
        return ResponseEntity.noContent().build();
    }

    // ==================== Voraussetzungen abrufen ====================

    /**
     * Gibt alle Voraussetzungen eines Moduls zurück.
     */
    @Operation(summary = "Modulvoraussetzungen abrufen")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200",
                    description = "Voraussetzungen erfolgreich abgerufen"),
            @ApiResponse(responseCode = "401",
                    description = "Nicht authentifiziert"),
            @ApiResponse(responseCode = "403",
                    description = "Keine Administratorberechtigung"),
            @ApiResponse(responseCode = "404",
                    description = "Modul nicht gefunden")
    })
    @GetMapping("/{modulId}/voraussetzungen")
    public List<AdminModulVoraussetzungResponse> getVoraussetzungen(
            @PathVariable("modulId") Long modulId) {

        return adminModulService.getVoraussetzungen(modulId);
    }

    // ==================== Voraussetzungen erstellen ====================

    /**
     * Erstellt eine neue NV-, EV- oder LP-Voraussetzung.
     */
    @Operation(summary = "Modulvoraussetzung erstellen")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201",
                    description = "Voraussetzung erstellt"),
            @ApiResponse(responseCode = "400",
                    description = "Ungültige Eingaben oder Modulabhängigkeit"),
            @ApiResponse(responseCode = "401",
                    description = "Nicht authentifiziert"),
            @ApiResponse(responseCode = "403",
                    description = "Keine Administratorberechtigung"),
            @ApiResponse(responseCode = "404",
                    description = "Modul nicht gefunden"),
            @ApiResponse(responseCode = "409",
                    description = "Voraussetzung existiert bereits")
    })
    @PostMapping("/{modulId}/voraussetzungen")
    @ResponseStatus(HttpStatus.CREATED)
    public AdminModulVoraussetzungResponse createVoraussetzung(
            @PathVariable("modulId") Long modulId,
            @Valid @RequestBody AdminModulVoraussetzungRequest request) {

        return adminModulService.createVoraussetzung(
                modulId,
                request
        );
    }

    // ==================== Voraussetzungen bearbeiten ====================

    /**
     * Bearbeitet eine bestehende NV- oder EV-Voraussetzung.
     */
    @Operation(summary = "NV- oder EV-Voraussetzung bearbeiten")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200",
                    description = "Voraussetzung aktualisiert"),
            @ApiResponse(responseCode = "400",
                    description = "Ungültige Eingaben oder Modulabhängigkeit"),
            @ApiResponse(responseCode = "401",
                    description = "Nicht authentifiziert"),
            @ApiResponse(responseCode = "403",
                    description = "Keine Administratorberechtigung"),
            @ApiResponse(responseCode = "404",
                    description = "Voraussetzung oder Modul nicht gefunden"),
            @ApiResponse(responseCode = "409",
                    description = "Voraussetzung existiert bereits")
    })
    @PutMapping("/{modulId}/voraussetzungen/modul/{vorausgesetztesModulId}")
    public AdminModulVoraussetzungResponse updateModulVoraussetzung(
            @PathVariable("modulId") Long modulId,
            @PathVariable("vorausgesetztesModulId") Long vorausgesetztesModulId,
            @Valid @RequestBody AdminModulVoraussetzungRequest request) {

        return adminModulService.updateModulVoraussetzung(
                modulId,
                vorausgesetztesModulId,
                request
        );
    }

    /**
     * Bearbeitet eine bestehende LP-Voraussetzung.
     */
    @Operation(summary = "LP-Voraussetzung bearbeiten")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200",
                    description = "LP-Voraussetzung aktualisiert"),
            @ApiResponse(responseCode = "400",
                    description = "Ungültige Eingaben"),
            @ApiResponse(responseCode = "401",
                    description = "Nicht authentifiziert"),
            @ApiResponse(responseCode = "403",
                    description = "Keine Administratorberechtigung"),
            @ApiResponse(responseCode = "404",
                    description = "Voraussetzung oder Modul nicht gefunden"),
            @ApiResponse(responseCode = "409",
                    description = "Voraussetzung existiert bereits")
    })
    @PutMapping("/{modulId}/voraussetzungen/lp/{lpVoraussetzungId}")
    public AdminModulVoraussetzungResponse updateLpVoraussetzung(
            @PathVariable("modulId") Long modulId,
            @PathVariable("lpVoraussetzungId") Long lpVoraussetzungId,
            @Valid @RequestBody AdminModulVoraussetzungRequest request) {

        return adminModulService.updateLpVoraussetzung(
                modulId,
                lpVoraussetzungId,
                request
        );
    }

    // ==================== Voraussetzungen entfernen ====================

    /**
     * Entfernt eine bestehende NV- oder EV-Voraussetzung.
     */
    @Operation(summary = "NV- oder EV-Voraussetzung entfernen")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204",
                    description = "Voraussetzung entfernt"),
            @ApiResponse(responseCode = "401",
                    description = "Nicht authentifiziert"),
            @ApiResponse(responseCode = "403",
                    description = "Keine Administratorberechtigung"),
            @ApiResponse(responseCode = "404",
                    description = "Voraussetzung nicht gefunden")
    })
    @DeleteMapping("/{modulId}/voraussetzungen/modul/{vorausgesetztesModulId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteModulVoraussetzung(
            @PathVariable("modulId") Long modulId,
            @PathVariable("vorausgesetztesModulId") Long vorausgesetztesModulId) {

        adminModulService.deleteModulVoraussetzung(
                modulId,
                vorausgesetztesModulId
        );
    }

    /**
     * Entfernt eine bestehende LP-Voraussetzung.
     */
    @Operation(summary = "LP-Voraussetzung entfernen")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204",
                    description = "LP-Voraussetzung entfernt"),
            @ApiResponse(responseCode = "401",
                    description = "Nicht authentifiziert"),
            @ApiResponse(responseCode = "403",
                    description = "Keine Administratorberechtigung"),
            @ApiResponse(responseCode = "404",
                    description = "Voraussetzung nicht gefunden")
    })
    @DeleteMapping("/{modulId}/voraussetzungen/lp/{lpVoraussetzungId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteLpVoraussetzung(
            @PathVariable("modulId") Long modulId,
            @PathVariable("lpVoraussetzungId") Long lpVoraussetzungId) {

        adminModulService.deleteLpVoraussetzung(
                modulId,
                lpVoraussetzungId
        );
    }

    // ==================== Fehlerbehandlung ====================

    /**
     * Gibt konkrete Fehlermeldungen an das Frontend zurück.
     */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> fehlerAntwort(
            ResponseStatusException fehler) {

        String meldung = fehler.getReason() != null
                ? fehler.getReason()
                : "Die Anfrage konnte nicht verarbeitet werden.";

        return ResponseEntity
                .status(fehler.getStatusCode())
                .body(Map.of("message", meldung));
    }

    /**
     * Gibt Fehlermeldungen bei ungültigen Eingabefeldern zurück.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> validierungsFehler(
            MethodArgumentNotValidException fehler) {

        String meldung = fehler.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(f -> f.getDefaultMessage())
                .filter(m -> m != null)
                .findFirst()
                .orElse("Ungültige Eingabe.");

        return ResponseEntity
                .badRequest()
                .body(Map.of("message", meldung));
    }
}