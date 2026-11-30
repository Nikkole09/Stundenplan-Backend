package htw.projekt.stundenplan.backend.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Schickt die Bestätigungs-E-Mail nach der Registrierung.
 *
 * @author: Maeva Nguemezi
 */
@Service
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;

    @Value("${SMTP_FROM}")
    private String absender;

    @Value("${app.frontend-url:http://localhost:4200}")
    private String frontendUrl;

    public EmailServiceImpl(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    /**
     * Schickt eine E-Mail mit Bestätigungs-Link an die HTW-Mail.
     *
     * @param email E-Mail-Adresse vom neuen User
     * @param name Name vom neuen User
     * @param token Bestätigungs-Token, 24 Stunden gültig
     */
    @Override
    public void sendBestaetigungsMail(String email, String name, String token) {
        String link = frontendUrl + "/bestaetigen?token=" + token;

        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setFrom(absender);
        mail.setTo(email);
        mail.setSubject("Bitte bestätige deine E-Mail - Stundenplan");
        mail.setText("Hallo " + name + ",\n\n"
                + "danke für deine Registrierung\n\n"
                + "Bitte klick auf diesen Link, um deine E-Mail zu bestätigen:\n"
                + link + "\n\n"
                + "Der Link ist 24 Stunden gültig.\n\n"
                + "Viele Grüße\n"
                + "Dein Team Powergirls");

        mailSender.send(mail);
    }
}