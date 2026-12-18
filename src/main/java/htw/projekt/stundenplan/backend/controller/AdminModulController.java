package htw.projekt.stundenplan.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import htw.projekt.stundenplan.backend.dto.AdminModulRequest;
import htw.projekt.stundenplan.backend.dto.AdminModulResponse;
import htw.projekt.stundenplan.backend.repository.ModulRepository;
import htw.projekt.stundenplan.backend.service.AdminModulService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * REST-Controller für die administrative Modulverwaltung.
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

    /**
     * Gibt alle vorhandenen Module zurück.
     */
    @Operation(
        summary = "Alle Module abrufen",
        description = "Gibt alle Module für berechtigte Administratoren zurück."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Module erfolgreich abgerufen"
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Nicht authentifiziert"
        ),
        @ApiResponse(
            responseCode = "403",
            description = "Keine Administratorberechtigung"
        )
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
        @ApiResponse(responseCode = "201", description = "Modul erstellt"),
        @ApiResponse(responseCode = "400", description = "Ungültige Eingabedaten"),
        @ApiResponse(responseCode = "401", description = "Nicht authentifiziert"),
        @ApiResponse(responseCode = "403", description = "Keine Administratorberechtigung"),
        @ApiResponse(responseCode = "404", description = "Studienordnung nicht gefunden"),
        @ApiResponse(responseCode = "409", description = "Modulnummer bereits vorhanden")
    })
    @PostMapping
    public ResponseEntity<AdminModulResponse> createModule(
            @Valid @RequestBody AdminModulRequest request) {

        AdminModulResponse response =
                adminModulService.createModule(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Bearbeitet ein vorhandenes Modul anhand seiner ID.
     */
    @Operation(summary = "Vorhandenes Modul bearbeiten")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Modul aktualisiert"),
        @ApiResponse(responseCode = "400", description = "Ungültige Eingabedaten"),
        @ApiResponse(responseCode = "401", description = "Nicht authentifiziert"),
        @ApiResponse(responseCode = "403", description = "Keine Administratorberechtigung"),
        @ApiResponse(responseCode = "404", description = "Modul oder Studienordnung nicht gefunden"),
        @ApiResponse(responseCode = "409", description = "Modulnummer bereits vorhanden")
    })
    @PutMapping("/{id}")
    public ResponseEntity<AdminModulResponse> updateModule(
            @PathVariable("id") Long id,
            @Valid @RequestBody AdminModulRequest request) {

        return ResponseEntity.ok(
                adminModulService.updateModule(id, request)
        );
    }
}