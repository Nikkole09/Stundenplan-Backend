package htw.projekt.stundenplan.backend.controller;

import htw.projekt.stundenplan.backend.dto.dashboard.DashboardModule;
import htw.projekt.stundenplan.backend.dto.semesterplan.SemesterplanPruefungResponse;
import htw.projekt.stundenplan.backend.dto.semesterplan.SemesterplanResponse;
import htw.projekt.stundenplan.backend.dto.semesterplan.SemesterplanSaveRequest;
import htw.projekt.stundenplan.backend.entity.Benutzerkonto;
import htw.projekt.stundenplan.backend.service.CurrentUserService;
import htw.projekt.stundenplan.backend.service.SemesterplanPruefungsService;
import htw.projekt.stundenplan.backend.service.SemesterplanService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.util.List;
import java.util.Map;

// REST-Schnittstellen für den persönlichen Semesterplan.
@RestController
@RequestMapping("/api/semesterplan")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Semesterplan", description = "Endpunkte zur individuellen Semesterplanung")
public class SemesterplanController {

    private final CurrentUserService currentUserService;
    private final SemesterplanService semesterplanService;
    private final SemesterplanPruefungsService semesterplanPruefungsService;

    public SemesterplanController(
                CurrentUserService currentUserService,
                SemesterplanService semesterplanService,
                SemesterplanPruefungsService semesterplanPruefungsService
        ) {

        this.currentUserService = currentUserService;
        this.semesterplanService = semesterplanService;
        this.semesterplanPruefungsService = semesterplanPruefungsService;
        }

    // Lädt den persönlichen Semesterplan der angemeldeten Studentin.
    @GetMapping
    public SemesterplanResponse ladeSemesterplan(
            Authentication authentication) {

        Benutzerkonto benutzerin = currentUserService
                .requireUser(authentication);

        return semesterplanService.ladeSemesterplan(benutzerin);
    }

    // Lädt alle Module, die noch hinzugefügt werden dürfen.
    @GetMapping("/verfuegbare-module")
    public List<DashboardModule> ladeVerfuegbareModule(
            Authentication authentication) {

        Benutzerkonto benutzerin = currentUserService
                .requireUser(authentication);

        return semesterplanService.ladeVerfuegbareModule(benutzerin);
    }

    // Speichert den vollständigen persönlichen Semesterplan.
    @PutMapping
    public ResponseEntity<Void> speichereSemesterplan(
            Authentication authentication,
            @Valid @RequestBody SemesterplanSaveRequest request) {

        Benutzerkonto benutzerin = currentUserService
                .requireUser(authentication);

        semesterplanService.speichereSemesterplan(benutzerin, request);

        return ResponseEntity.noContent().build();
    }

    // Gibt Fehlermeldungen bei ungültigen Planungsdaten zurück.
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handlePlanungsfehler(
            IllegalArgumentException exception) {

        return ResponseEntity.badRequest()
                .body(Map.of("message", exception.getMessage()));
    }

    // Behandelt ungültige Daten aus dem Request.
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidierungsfehler(
            MethodArgumentNotValidException exception) {

        return ResponseEntity.badRequest()
                .body(Map.of(
                        "message",
                        "Die übermittelten Planungsdaten sind ungültig."
                ));
    }

        // Überprüft den persönlichen Semesterplan ohne ihn zu speichern.
        @Operation(
                summary = "Semesterplan  auf Planungskonflikte prüfen",
                description = "Überprüft den persönlichen Semesterplan auf "
                + "fehlende Voraussetzungen und unpassende Angebotssemester, "
                + "ohne die Planungsdaten zu speichern."
        )

        @ApiResponses(value = {
                @ApiResponse(
                        responseCode = "200",
                        description = "Semesterplan erfolgreich überprüft"
                ),
                @ApiResponse(
                        responseCode = "400",
                        description = "Ungültige Planungsdaten"
                ),
                @ApiResponse(
                        responseCode = "401",
                        description = "Nicht authentifiziert"
                ),
                @ApiResponse(
                        responseCode = "403",
                        description = "Keine Studierendenberechtigung"
                )
        })

        @PostMapping("/pruefen")
        public SemesterplanPruefungResponse pruefeSemesterplan(
                Authentication authentication,
                @Valid @RequestBody SemesterplanSaveRequest request
        ){

                Benutzerkonto benutzerin = currentUserService.requireUser(authentication);

                return semesterplanPruefungsService.pruefeSemesterplan(
                        benutzerin,
                        request
                );
        }
}