package htw.projekt.stundenplan.backend.controller;

import htw.projekt.stundenplan.backend.dto.notenspiegel.NotenspiegelBestaetigen;
import htw.projekt.stundenplan.backend.dto.notenspiegel.NotenspiegelVorschau;
import htw.projekt.stundenplan.backend.entity.Benutzerkonto;
import htw.projekt.stundenplan.backend.repository.BenutzerkontoRepository;
import htw.projekt.stundenplan.backend.service.NotenspiegelService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * Controller für den Notenspiegel-Import.
 *
 * Hier lädt die Studentin ihre Notenspiegel-PDF hoch.
 * Die Datei wird geprüft, ob sie eine gültige PDF ist und ob sie die maximale Größe einhält.
 *
 * @author : Maeva Nguemezi
 */
@RestController
@RequestMapping("/api/notenspiegel")
@Tag(name = "Notenspiegel", description = "Notenspiegel als PDF hochladen und importieren")
public class NotenspiegelController {

    private final NotenspiegelService notenspiegelService;
    private final BenutzerkontoRepository benutzerkontoRepository;

    public NotenspiegelController(NotenspiegelService notenspiegelService,
                                  BenutzerkontoRepository benutzerkontoRepository) {
        this.notenspiegelService = notenspiegelService;
        this.benutzerkontoRepository = benutzerkontoRepository;
    }


    /**
     * Nimmt eine Notenspiegel-PDF entgegen und prüft sie.
     *
     * Wenn alle Prüfungen passen, wird die Datei angenommen.
     *
     * @param file die hochgeladene Notenspiegel-PDF, max. 10 MB
     * @return Meldung, ob die Datei angenommen oder abgelehnt wurde
     */
    @Operation(
            summary = "Notenspiegel-PDF hochladen",
            description = "Lädt eine Notenspiegel-PDF hoch und prüft sie. " +
                    "Erlaubt sind nur PDFs bis 10 MB."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Datei wurde angenommen",
                    content = @Content(schema = @Schema(example = "{\"meldung\": \"Datei angenommen\"}"))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Keine Datei oder keine PDF",
                    content = @Content(schema = @Schema(example = "{\"meldung\": \"Bitte nur eine PDF hochladen\"}"))
            ),
            @ApiResponse(
                    responseCode = "413",
                    description = "Datei ist zu groß, max. 10 MB",
                    content = @Content(schema = @Schema(example = "{\"meldung\": \"Datei ist zu groß, max. 10 MB\"}"))
            )
    })
    @PostMapping(value ="/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, String>> upload(
            @Parameter(
                    description = "Notenspiegel als PDF-Datei, max. 10 MB",
                    required = true
            )
            @RequestParam("file") MultipartFile file) {

        // Keine Datei?
        if (file == null || file.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("meldung", "Bitte eine PDF auswaehlen"));
        }

        // Keine PDF? Nur Dateiname prüfen
        String dateiname = file.getOriginalFilename();
        if (dateiname == null || !dateiname.toLowerCase().endsWith(".pdf")) {
            return ResponseEntity.badRequest()
                    .body(Map.of("meldung", "Bitte nur eine PDF hochladen"));
        }

        // Zu groß? Max. 10 MB
        long maxGroesse = 10L * 1024 * 1024;
        if (file.getSize() > maxGroesse) {
            return ResponseEntity.status(HttpStatus.CONTENT_TOO_LARGE)
                    .body(Map.of("meldung", "Datei ist zu groß, max. 10 MB"));
        }

        // Datei annehmen
        return ResponseEntity.ok(Map.of("meldung", "Datei angenommen"));
    }

    /**
     * Liest die PDF aus und gibt die Vorschau mit Status und Haken zurück.
     *
     * @param datei die hochgeladene Notenspiegel-PDF
     * @return Liste mit allen Leistungen aus der PDF + Vorschau-Status
     */
    @Operation(
            summary = "Notenspiegel-Vorschau aus PDF lesen",
            description = "Liest die PDF aus und zeigt jede Leistung mit Status NEU, VORHANDEN, KONFLIKT oder NICHT_ZUGEORDNET."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Vorschau wurde erstellt"),
            @ApiResponse(responseCode = "400", description = "PDF ist leer oder enthält keine Leistungen"),
            @ApiResponse(responseCode = "401", description = "Nicht eingeloggt")
    })
    @PostMapping(value = "/vorschau", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> vorschau(
            @Parameter(description = "Notenspiegel als PDF-Datei", required = true)
            @RequestPart("datei") MultipartFile datei) {
        try {
            Long benutzerId = holeBenutzerId();
            List<NotenspiegelVorschau> vorschau = notenspiegelService.leseVorschau(datei, benutzerId);
            return ResponseEntity.ok(vorschau);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("fehler", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("fehler", "PDF konnte nicht gelesen werden"));
        }
    }

    /**
     * Speichert nur die Leistungen, die in der Vorschau angehakt wurden.
     *
     * @param bestaetigen Einträge aus dem Frontend + ob KONFLIKT überschrieben werden darf
     * @return Anzahl der wirklich gespeicherten Leistungen
     */
    @Operation(
            summary = "Angehakte Leistungen aus der Vorschau speichern",
            description = "Speichert nur die angehakten Leistungen. VORHANDEN und NICHT_ZUGEORDNET werden nie gespeichert. KONFLIKT nur, wenn konflikteUeberschreiben = true."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Leistungen wurden gespeichert"),
            @ApiResponse(responseCode = "401", description = "Nicht eingeloggt")
    })
    @PostMapping("/bestaetigen")
    public ResponseEntity<?> bestaetigen(@RequestBody NotenspiegelBestaetigen bestaetigen) {
        Long benutzerId = holeBenutzerId();
        int gespeichert = notenspiegelService.bestaetige(bestaetigen, benutzerId);
        return ResponseEntity.ok(Map.of(
                "gespeichert", gespeichert,
                "nachricht", gespeichert + " Leistungen importiert"
        ));
    }

    /**
     * Holt die Id vom eingeloggten User aus dem Token.
     * Der Token hat nur die E-Mail, deswegen holen wir den User aus der DB.
     */
    private Long holeBenutzerId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String email = auth.getName(); // Das ist die E-Mail aus dem JWT-Token
        Benutzerkonto benutzer = benutzerkontoRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Benutzer nicht gefunden"));
        return benutzer.getId();
    }
}