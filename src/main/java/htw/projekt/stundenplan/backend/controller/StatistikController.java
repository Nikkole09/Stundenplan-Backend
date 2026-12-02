package htw.projekt.stundenplan.backend.controller;

import htw.projekt.stundenplan.backend.dto.StatistikDTO;
import htw.projekt.stundenplan.backend.service.StatistikService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Stellt die Statistik einer Kohorte bereit.
 *
 * @author Danusika Kirupakaran
 */
@RestController
public class StatistikController {

    private final StatistikService statistikService;

    // Spring übergibt den Service für die Berechnung.
    public StatistikController(StatistikService statistikService) {
        this.statistikService = statistikService;
    }

    // Liest die Kohorte aus der URL und gibt ihre Statistik zurück.
    @GetMapping("/api/statistik")
    public StatistikDTO getStatistik(
            @RequestParam("kohorte") String kohorte) {

        return statistikService.getStatistik(kohorte);
    }
}