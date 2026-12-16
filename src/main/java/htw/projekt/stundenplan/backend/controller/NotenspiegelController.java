package htw.projekt.stundenplan.backend.controller;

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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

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
            return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                    .body(Map.of("meldung", "Datei ist zu groß, max. 10 MB"));
        }

        // Datei annehmen
        return ResponseEntity.ok(Map.of("meldung", "Datei angenommen"));
    }
}