package htw.projekt.stundenplan.backend.service;

import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import htw.projekt.stundenplan.backend.dto.profil.PasswortAendernRequest;
import htw.projekt.stundenplan.backend.entity.Benutzerkonto;
import htw.projekt.stundenplan.backend.enums.Rolle;
import htw.projekt.stundenplan.backend.repository.BenutzerkontoRepository;
import htw.projekt.stundenplan.backend.repository.PasswortResetTokenRepository;

@Service
public class ProfilPasswortService {

    private final CurrentUserService currentUserService;
    private final BenutzerkontoRepository benutzerkontoRepository;
    private final PasswordEncoder passwordEncoder;
    private final PasswortResetTokenRepository resetTokenRepository;

    public ProfilPasswortService(
            CurrentUserService currentUserService,
            BenutzerkontoRepository benutzerkontoRepository,
            PasswordEncoder passwordEncoder,
            PasswortResetTokenRepository resetTokenRepository) {

        this.currentUserService = currentUserService;
        this.benutzerkontoRepository = benutzerkontoRepository;
        this.passwordEncoder = passwordEncoder;
        this.resetTokenRepository = resetTokenRepository;
    }

    @Transactional
    public void passwortAendern(
            Authentication authentication,
            PasswortAendernRequest request) {

        // Ladet das eigene Konto
        Benutzerkonto konto =
                currentUserService.requireUser(authentication);

        // Nur Professor:innen dürfen diese Funktion verwenden
        if (konto.getRolle() != Rolle.ROLE_PROF) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Diese Funktion ist nur für Professor:innen verfügbar."
            );
        }

        // Prüft, ob alle Eingaben da sind
        if (request == null
                || request.aktuellesPasswort() == null
                || request.aktuellesPasswort().isEmpty()
                || request.neuesPasswort() == null
                || request.passwortBestaetigung() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Bitte alle Passwortfelder ausfüllen."
            );
        }

        // Prüft aktuelle Passwort
        if (!passwordEncoder.matches(
                request.aktuellesPasswort(),
                konto.getPasswordHash())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Das aktuelle Passwort ist falsch."
            );
        }

        String neuesPasswort = request.neuesPasswort();

        // Prüft ob das Passwort mindestens 8 Zeichen und höchstens 72 Bytes hat
        if (neuesPasswort.length() < 8
                || neuesPasswort.getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Das neue Passwort muss mindestens 8 Zeichen haben "
                            + "und darf höchstens 72 UTF-8-Bytes lang sein."
            );
        }

        // Prüft ob beide neuen Passwörter gleich sind
        if (!neuesPasswort.equals(request.passwortBestaetigung())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Die neuen Passwörter stimmen nicht überein."
            );
        }

        // Das neue Passwort wird als BCrypt-Hash gespeichert
        konto.setPasswordHash(passwordEncoder.encode(neuesPasswort));
        benutzerkontoRepository.save(konto);

        // // Alte Passwort-Reset-Links werden ungültig.
        resetTokenRepository.deleteByBenutzerkonto(konto);
    }

}