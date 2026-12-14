package htw.projekt.stundenplan.backend.controller;

import htw.projekt.stundenplan.backend.entity.Benutzerkonto;
import htw.projekt.stundenplan.backend.service.CurrentUserService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

/**
 * 
 * Hier kann jede angemeldete Person ihr eigenes Profil ansehen.
 * Das Profil zeigt Name, E-Mail-Adresse, Rolle und Profilbild.
 *
 * @author Danusika Kirupakaran
 */
 
@RestController
@RequestMapping("/api/profil")
public class ProfilController {

    private final CurrentUserService currentUserService;

    
    public ProfilController(CurrentUserService currentUserService) {
        this.currentUserService = currentUserService;
    }

    @GetMapping
    public ProfilResponse eigenesProfil(Authentication authentication) {
        // Hier wird das Konto der angemeldeten Person geladen.
        Benutzerkonto konto = currentUserService.requireUser(authentication);

        // Wenn kein Profilbild dann werden die Initialen angezeigt.
        return new ProfilResponse(
                konto.getName(),
                konto.getEmail(),
                konto.getRolle().name(),
                konto.getProfilbild() == null ? null : "/api/profil/bild"
        );
    }
    @GetMapping("/bild")
    public ResponseEntity<byte[]> eigenesProfilbild(Authentication authentication) {
    // Das Profilbild des angemeldeten Kontos laden.
                 Benutzerkonto konto = currentUserService.requireUser(authentication);
                 byte[] bild = konto.getProfilbild();

        if (bild == null) {
                return ResponseEntity.notFound().build();
    }

        return ResponseEntity.ok()
                 .cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType(konto.getProfilbildContentType()))
                .body(bild);
}

    // Enthält die Angaben, die auf der Profilseite angezeigt werden.
    public record ProfilResponse(
            String name,
            String email,
            String rolle,
            String profilbildUrl
    ) {}
}
