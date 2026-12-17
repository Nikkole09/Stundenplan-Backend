package htw.projekt.stundenplan.backend.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import htw.projekt.stundenplan.backend.dto.AdminModulResponse;
import htw.projekt.stundenplan.backend.repository.ModulRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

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

    public AdminModulController(ModulRepository modulRepository) {
        this.modulRepository = modulRepository;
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
}