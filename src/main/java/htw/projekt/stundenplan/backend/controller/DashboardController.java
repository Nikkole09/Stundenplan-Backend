package htw.projekt.stundenplan.backend.controller;

import htw.projekt.stundenplan.backend.dto.dashboard.DashboardResponse;
import htw.projekt.stundenplan.backend.dto.dashboard.DashboardUser;
import htw.projekt.stundenplan.backend.entity.Benutzerkonto;
import htw.projekt.stundenplan.backend.service.CurrentUserService;
import htw.projekt.stundenplan.backend.service.DashboardOnboardingService;
import htw.projekt.stundenplan.backend.service.DashboardService;
import htw.projekt.stundenplan.backend.dto.dashboard.DashboardModule;
import htw.projekt.stundenplan.backend.dto.dashboard.DashboardSemester;
import htw.projekt.stundenplan.backend.dto.dashboard.ModuleStatusRequest;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;
import java.math.BigDecimal;

/**
 * REST-Endpunkte für die persönliche Dashboard-Übersicht.
 *
 * @author Khawla Yousef
 */
@RestController
@RequestMapping("/api/dashboard")//hier definiere ich mein Controller und die basis-URL meiner API
public class DashboardController {

    private final CurrentUserService currentUserService;
    private final DashboardOnboardingService onboardingService;
    private final DashboardService dashboardService;

    public DashboardController(
            CurrentUserService currentUserService,
            DashboardOnboardingService onboardingService, DashboardService dashboardService) {
        this.currentUserService = currentUserService;
        this.onboardingService = onboardingService;
        this.dashboardService = dashboardService;
    }

    /**
     * GET-Endpunkt: Lädt die Startseite.
     * Schickt die Profildaten und den Status für die Willkommens-Box an das Frontend.
     */
    @GetMapping
    public DashboardResponse getDashboard(Authentication authentication) {
        Benutzerkonto user = currentUserService.requireUser(authentication);//ruft (CurrentUser)Service findet die angemeldete studentin

        DashboardUser dashboardUser = new DashboardUser(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getProfilbild() == null ? null : "/api/profil/bild" // Wenn kein Profilbild da ist, zeigt der Header die Initialen
        );

        List<DashboardModule> modules = dashboardService.loadModules(user);  // Module der Studienordnung und Fortschritte laden

        int semesterCount = user.getStudienordnung().getStandardsemester();
        List<DashboardSemester> semesters = dashboardService.groupBySemester(modules, semesterCount);

        // LP aus den echten Modulen berechnen.
        int completedEcts = dashboardService.calculateCompletedEcts(
                modules
        );

        // Das Studienziel stammt aus der Studienordnung.
        Integer totalEcts = user.getStudienordnung().getGesamtEcts();

        // Notendurchschnitt anhand der bestandenen Module berechnen.
        BigDecimal weightedAverage = dashboardService.calculateWeightedAverage(modules);

        long plannedSemesters = dashboardService.countPlannedSemesters(user);
        long plannedModules = dashboardService.countPlannedModules(user);

        // Kennung der tatsächlich zugeordneten Studienordnung.
        String studienordnung = user.getStudienordnung().getKennung();

     // Dashboard-Antwort mit echten Moduldaten zurückgeben (davor waren sie auf null)
        return new DashboardResponse(
            dashboardUser,
            !user.isDashboardOnboardingDone(),
            completedEcts,
            totalEcts,
            weightedAverage,
            semesters,
            plannedSemesters,
            plannedModules,
            studienordnung,
            null,
            dashboardService.ermittleLpFortschritt(user, modules)
        );
    }
    /**
     * PATCH-Endpunkt: Wird aufgerufen, wenn die Studentin die Willkommens-Box wegdrückt.
     * Speichert ab, dass das Onboarding erledigt ist.
     */
    @PatchMapping("/onboarding")
    public ResponseEntity<Void> finishOnboarding(
            Authentication authentication) {
        Benutzerkonto user = currentUserService.requireUser(authentication);
        onboardingService.finishOnboarding(user);// ruft den onboardingservice
        return ResponseEntity.noContent().build();
    }

    /**
     * Aktualisiert den Status eines Moduls.
     *
     * Die Benutzeridentität kommt aus der Anmeldung, nicht aus dem Request.
    */
   @PutMapping("/modules/{moduleId}/status")
   public ResponseEntity<Void> updateModuleStatus(
    Authentication authentication,
    @PathVariable Long moduleId,
    @RequestBody ModuleStatusRequest request) {
        Benutzerkonto user = currentUserService.requireUser(authentication);
        dashboardService.saveModuleStatus(user, moduleId, request);
        return ResponseEntity.noContent().build();
    }
}