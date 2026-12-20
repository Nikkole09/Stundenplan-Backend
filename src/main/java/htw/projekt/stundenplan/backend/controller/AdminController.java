
package htw.projekt.stundenplan.backend.controller;

import java.util.List;

import htw.projekt.stundenplan.backend.dto.ProfessorCreateRequest;
import htw.projekt.stundenplan.backend.dto.ProfessorCreateResponse;
import htw.projekt.stundenplan.backend.dto.BenutzerkontoResponse;
import htw.projekt.stundenplan.backend.service.ProfessorService;
import htw.projekt.stundenplan.backend.service.BenutzerkontoService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST-Controller für administrative Funktionen.
 *
 * Ermöglicht Administratorinnen das Anlegen
 * neuer Professorenkonten und das Abrufen
 * bestehender Professoren- und Studierendenkonten.
 *
 * @author Nicole Eisner
 */
@RestController
@RequestMapping("/api/admin")
@Tag(
    name = "Admin-Verwaltung",
    description = "Endpunkte zur Verwaltung durch Administratorinnen"
)
public class AdminController {

    private final ProfessorService professorService;
    private final BenutzerkontoService benutzerkontoService;

    public AdminController(
            ProfessorService professorService,
            BenutzerkontoService benutzerkontoService) {

        this.professorService = professorService;
        this.benutzerkontoService = benutzerkontoService;
    }

    /**
     * Erstellt ein neues Professorenkonto.
     *
     * @param request Name und E-Mail des Professors
     * @return ID und Initialpasswort des neu erstellten Kontos
     */
    @Operation(
        summary = "Professorenkonto erstellen",
        description = "Erstellt ein neues Professorenkonto "
            + "mit der Rolle ROLE_PROF. "
            + "Das Initialpasswort wird einmalig zurückgegeben. "
            + "Beim ersten Login muss das Passwort geändert werden. "
            + "Nur Administratorinnen dürfen diesen Endpunkt aufrufen."
    )

    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "201",
            description = "Professorenkonto erfolgreich erstellt, ID und Initialpasswort zurückgegeben"
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Ungültige Eingabedaten"
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Nicht authentifiziert"
        ),
        @ApiResponse(
            responseCode = "403",
            description = "Keine Administratorberechtigung"
        ),
        @ApiResponse(
            responseCode = "409",
            description = "E-Mail-Adresse bereits registriert"
        )
    })

     @PostMapping("/professors")
    public ResponseEntity<ProfessorCreateResponse> createProfessor(
            @Valid @RequestBody ProfessorCreateRequest request) {

        // Professorenkonto erstellen und Antwortdaten erhalten
        ProfessorCreateResponse response =
                professorService.createProfessor(request);

        // ID und Initialpasswort zurückgeben, ohne die Antwort zu cachen
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .cacheControl(CacheControl.noStore())
                .body(response);
    }

    /**
     * Ruft alle Professoren- und Studierendenkonten ab.
     *
     * @return Liste der benötigten Kontodaten
     */
    @Operation(
        summary = "Benutzerkonten abrufen",
        description = "Lädt alle Professoren- und Studierendenkonten "
            + "mit ID, Name, E-Mail-Adresse und Rolle. "
            + "Sensible Daten werden nicht zurückgegeben. "
            + "Nur Administratorinnen dürfen diesen Endpunkt aufrufen."
    )
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Benutzerkonten erfolgreich abgerufen"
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
    @GetMapping("/accounts")
    public ResponseEntity<List<BenutzerkontoResponse>> getBenutzerkonten() {

        // Professoren- und Studierendenkonten abrufen
        List<BenutzerkontoResponse> konten =
                benutzerkontoService.getBenutzerkonten();

        // Kontenliste zurückgeben, ohne die Antwort zu cachen
        return ResponseEntity
                .ok()
                .cacheControl(CacheControl.noStore())
                .body(konten);
    }
}
