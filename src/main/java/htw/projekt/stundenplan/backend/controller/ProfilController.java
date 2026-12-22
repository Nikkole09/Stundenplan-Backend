package htw.projekt.stundenplan.backend.controller;
import htw.projekt.stundenplan.backend.repository.BenutzerkontoRepository;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import htw.projekt.stundenplan.backend.entity.Benutzerkonto;
import htw.projekt.stundenplan.backend.service.CurrentUserService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import io.swagger.v3.oas.annotations.Operation;
import htw.projekt.stundenplan.backend.service.ProfilPasswortService;
import htw.projekt.stundenplan.backend.dto.profil.PasswortAendernRequest;
import org.springframework.web.bind.annotation.RequestBody;
import java.util.Map;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.server.ResponseStatusException;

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

    
   // public ProfilController(CurrentUserService currentUserService) {
   //     this.currentUserService = currentUserService;
   // }
   // private final CurrentUserService currentUserService;
   private final BenutzerkontoRepository benutzerkontoRepository;
   private final ProfilPasswortService profilPasswortService;

    public ProfilController(CurrentUserService currentUserService,
                        BenutzerkontoRepository benutzerkontoRepository,
                        ProfilPasswortService profilPasswortService) {
    this.currentUserService = currentUserService;
    this.benutzerkontoRepository = benutzerkontoRepository;
    this.profilPasswortService = profilPasswortService;
}
    @Operation(
    summary = "Eigenes Profil anzeigen",
    description = "Zeigt Name, E-Mail-Adresse, Rolle und Profilbild-URL der angemeldeten Person an."
)

    @GetMapping
    public ProfilResponse eigenesProfil(Authentication authentication) {
        // Hier wird das Konto der angemeldeten Person geladen.
        Benutzerkonto konto = currentUserService.requireUser(authentication);

        // Nur Studenten haben Studiengang, StuPO und Studienjahrgang
        boolean istStudent = konto.getRolle().name().equals("ROLE_STUDENT");

        String studiengang = null;
        String stupo = null;
        String studienjahrgang = null;

        if (istStudent) {
            studienjahrgang = konto.getStudienjahrgang();

            if (konto.getStudienordnung() != null) {
                studiengang = konto.getStudienordnung().getName();
                stupo = konto.getStudienordnung().getKennung();
            }
        }

        // Wenn kein Profilbild dann werden die Initialen angezeigt.
        return new ProfilResponse(
                konto.getName(),
                konto.getEmail(),
                konto.getRolle().name(),
                konto.getProfilbild() == null ? null : "/api/profil/bild",
                studiengang,
                stupo,
                studienjahrgang
        );

    }

    @Operation(
        summary = "Profilbild anzeigen",
        description = "Zeigt das gespeicherte Profilbild an. Wenn kein Bild vorhanden ist, wird der Statuscode 404 zurückgegeben."
    )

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

    @Operation(
    summary = "Profilbild hochladen oder ändern",
    description = "Speichert ein neues Profilbild oder ersetzt das jetzige  Bild. Erlaubt werden  PNG und JPEG bis 5 MB."
)   

    // Profilbild hochladen oder ändern.
    @PutMapping(value = "/bild", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Void> profilbildSpeichern(
        Authentication authentication,
        @RequestParam("bild") MultipartFile bild) throws IOException {

    // Das eigene Benutzerkonto laden.
    Benutzerkonto konto = currentUserService.requireUser(authentication);

    // Prüfen, ob ein Bild ausgewählt wurde.
    if (bild.isEmpty()) {
        return ResponseEntity.badRequest().build();
    }

    // Das Bild darf nicht größer als 5 MB sein.
    if (bild.getSize() > 5 * 1024 * 1024) {
        return ResponseEntity.status(413).build();
    }

        String bildtyp;

    // Das Dateiformat des Bildes prüfen.
    try (ImageInputStream stream =
            ImageIO.createImageInputStream(bild.getInputStream())) {

        if (stream == null) {
            return ResponseEntity.status(415).build();
        }

        var readers = ImageIO.getImageReaders(stream);

        if (!readers.hasNext()) {
            return ResponseEntity.status(415).build();
        }

        ImageReader reader = readers.next();

        try {
            String format = reader.getFormatName();

            // Nur PNG und JPEG sind erlaubt.
            if (format.equalsIgnoreCase("PNG")) {
                bildtyp = "image/png";
            } else if (format.equalsIgnoreCase("JPEG")) {
                bildtyp = "image/jpeg";
            } else {
                return ResponseEntity.status(415).build();
            }
        } finally {
            reader.dispose();
        }
    }

    // Bild im Benutzerkonto speichern.
    konto.setProfilbild(bild.getBytes(), bildtyp);
    benutzerkontoRepository.save(konto);

    return ResponseEntity.noContent().build();
}

    @Operation(
    summary = "Profilbild entfernen",
    description = "Entfernt das gespeicherte Profilbild der angemeldeten Person."

)
    // Das eigene Profilbild entfernen.
    @DeleteMapping("/bild")
    public ResponseEntity<Void> profilbildEntfernen(
    Authentication authentication) {

    Benutzerkonto konto = currentUserService.requireUser(authentication);

    // Bild und Bildtyp entfernen.
    konto.setProfilbild(null, null);
    benutzerkontoRepository.save(konto);

    return ResponseEntity.noContent().build();
}
@Operation(
    summary = "Eigenes Passwort ändern",
    description = "Ändert das Passwort der angemeldeten Professorin "
            + "oder des angemeldeten Professors."
)
@PutMapping("/passwort")
public ResponseEntity<Void> passwortAendern(
        Authentication authentication,
        @RequestBody PasswortAendernRequest request) {

    profilPasswortService.passwortAendern(authentication, request);
    return ResponseEntity.noContent().build();
}

    @Operation(
            summary = "Eigenen Namen ändern",
            description = "Ändert den Namen der angemeldeten Studentin. "
                    + "Nur Studenten dürfen ihren Namen ändern."
    )
    @PutMapping("/name")
    public ResponseEntity<Void> nameAendern(
            Authentication authentication,
            @RequestBody NameAendernRequest request) {

        // Das eigene Benutzerkonto laden
        Benutzerkonto konto = currentUserService.requireUser(authentication);

        // Nur Studenten dürfen ihren Namen ändern
        if (!konto.getRolle().name().equals("ROLE_STUDENT")) {
            return ResponseEntity.status(403).build();
        }

        // Der Name darf nicht leer sein
        if (request.name() == null || request.name().isBlank()) {
            return ResponseEntity.badRequest().build();
        }

        String neuerName = request.name().trim();

        // Gleiche Prüfung wie bei der Registrierung: Vorname und Nachname
        if (!neuerName.matches("^[A-Za-zÄÖÜäöü-]+\\s+[A-Za-zÄÖÜäöü-]+$")) {
            return ResponseEntity.badRequest().build();
        }

        // Neuen Namen im Benutzerkonto speichern
        konto.setName(neuerName);
        benutzerkontoRepository.save(konto);

        return ResponseEntity.noContent().build();
    }

    // Enthält den neuen Namen, der vom Frontend geschickt wird
    public record NameAendernRequest(
            String name
    ) {}
        

    // Enthält die Angaben, die auf der Profilseite angezeigt werden.
    public record ProfilResponse(
            String name,
            String email,
            String rolle,
            String profilbildUrl,
            String studiengang,
            String stupo,
            String studienjahrgang
    ) {}

 // Bei einem Fehler wird die Meldung an das Frontend geschickt   
@ExceptionHandler(ResponseStatusException.class)
public ResponseEntity<Map<String, String>> fehlerAntwort(
        ResponseStatusException fehler) {

    String meldung = fehler.getReason() != null
            ? fehler.getReason()
            : "Die Anfrage konnte nicht verarbeitet werden.";

    return ResponseEntity
            .status(fehler.getStatusCode())
            .body(Map.of("message", meldung));
}

    
}
