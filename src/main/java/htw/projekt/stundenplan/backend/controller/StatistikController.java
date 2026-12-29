package htw.projekt.stundenplan.backend.controller;

import java.io.IOException;
import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import htw.projekt.stundenplan.backend.dto.ModulStatistikDTO;
import htw.projekt.stundenplan.backend.dto.StatistikDTO;
import htw.projekt.stundenplan.backend.service.ModulStatistikService;
import htw.projekt.stundenplan.backend.service.StatistikPdfService;
import htw.projekt.stundenplan.backend.service.StatistikService;

/**
 * Stellt die Statistik einer Kohorte bereit.
 *
 * @author Danusika Kirupakaran
 */
@RestController
public class StatistikController {

    private final StatistikService statistikService;
    private final ModulStatistikService modulStatistikService;
    private final StatistikPdfService statistikPdfService;

    // Spring übergibt den Service für die Berechnung.
    public StatistikController(StatistikService statistikService,
            ModulStatistikService modulStatistikService,
            StatistikPdfService statistikPdfService) {

        this.statistikService = statistikService;
        this.modulStatistikService = modulStatistikService;
        this.statistikPdfService = statistikPdfService;
    }

    // Liest die Kohorte aus der URL und gibt ihre Statistik zurück.
    @GetMapping("/api/statistik")
    public StatistikDTO getStatistik(
            @RequestParam("kohorte") String kohorte) {

        return statistikService.getStatistik(kohorte);
    }

// hier wird Modulstatistik nach studienordnung und semester abgerufen
    @GetMapping("/api/statistik/module")
    public List<ModulStatistikDTO> getModulstatistik(
            @RequestParam("studienordnungId") Long studienordnungId,
            @RequestParam(value = "semester", required = false) Integer semester) {

        return modulStatistikService.getModulstatistik(
                studienordnungId, semester);
    }
    // Hier wird die allgemeine Statistik als PDF heruntergeladen

    @GetMapping(value = "/api/statistik/pdf",
            produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> statistikPdfHerunterladen(
            @RequestParam("kohorte") String kohorte) throws IOException {

        byte[] pdf = statistikPdfService.erstelleStatistikPdf(kohorte);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"Statistik.pdf\"")
                .body(pdf);
    }

// Hier wird die Modulstatistik als PDF heruntergeladen
    @GetMapping(value = "/api/statistik/module/pdf",
            produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> modulstatistikPdfHerunterladen(
            @RequestParam("studienordnungId") Long studienordnungId,
            @RequestParam(value = "semester", required = false) Integer semester) throws IOException {

        byte[] pdf = statistikPdfService.erstelleModulstatistikPdf(
                studienordnungId, semester);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"Modulstatistik.pdf\"")
                .body(pdf);
    }

}
