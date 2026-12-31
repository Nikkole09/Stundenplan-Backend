package htw.projekt.stundenplan.backend.controller;

import htw.projekt.stundenplan.backend.entity.Benutzerkonto;
import htw.projekt.stundenplan.backend.service.CurrentUserService;
import htw.projekt.stundenplan.backend.service.DokumenteService;

import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

/**
 * PDF-Downloads für Studenten.
 * Jeder bekommt nur seine eigenen Daten, weil der User immer aus der Anmeldung kommt.
 *
 * @author: Maeva Nguemezi
 */
@RestController
@RequestMapping("/api/dokumente")
public class DokumenteController {

    private final CurrentUserService currentUserService;
    private final DokumenteService dokumenteService;

    public DokumenteController(CurrentUserService currentUserService,
                               DokumenteService dokumenteService) {
        this.currentUserService = currentUserService;
        this.dokumenteService = dokumenteService;
    }

    @Operation(
            summary = "Studienfortschritt als PDF herunterladen",
            description = "Nur für Studenten. Enthält Module, Status, LP und Noten."
    )
    @GetMapping("/studienfortschritt")
    public ResponseEntity<byte[]> studienfortschritt(
            Authentication authentication) throws IOException {

        Benutzerkonto konto = currentUserService.requireUser(authentication);

        // Nur Studenten haben einen Studienfortschritt.
        if (!konto.getRolle().name().equals("ROLE_STUDENT")) {
            return ResponseEntity.status(403).build();
        }

        byte[] pdf = dokumenteService.studienfortschrittPdf(konto);
        return pdfAntwort(pdf, "studienfortschritt.pdf");
    }

    @Operation(
            summary = "Semesterplan als PDF herunterladen",
            description = "Nur für Studenten. Enthält den zuletzt gespeicherten Semesterplan."
    )
    @GetMapping("/semesterplan")
    public ResponseEntity<byte[]> semesterplan(
            Authentication authentication) throws IOException {

        Benutzerkonto konto = currentUserService.requireUser(authentication);

        // Nur Studenten haben einen Semesterplan.
        if (!konto.getRolle().name().equals("ROLE_STUDENT")) {
            return ResponseEntity.status(403).build();
        }

        byte[] pdf = dokumenteService.semesterplanPdf(konto);
        return pdfAntwort(pdf, "semesterplan.pdf");
    }

    // Sagt dem Browser: Das ist eine PDF-Datei zum Herunterladen.
    private ResponseEntity<byte[]> pdfAntwort(byte[] pdf, String dateiname) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(dateiname)
                                .build()
                                .toString())
                .body(pdf);
    }
}