package htw.projekt.stundenplan.backend.controller;

import htw.projekt.stundenplan.backend.dto.StatistikDTO;
import htw.projekt.stundenplan.backend.service.StatistikService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
import htw.projekt.stundenplan.backend.dto.ModulStatistikDTO;
import htw.projekt.stundenplan.backend.service.ModulStatistikService;

/**
 * Stellt die Statistik einer Kohorte bereit.
 *
 * @author Danusika Kirupakaran
 */
@RestController
public class StatistikController {

    private final StatistikService statistikService;
    private final ModulStatistikService modulStatistikService;

    // Spring übergibt den Service für die Berechnung.
    public StatistikController(StatistikService statistikService,ModulStatistikService modulStatistikService)
 {
        this.statistikService = statistikService;
        this.modulStatistikService = modulStatistikService;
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



}