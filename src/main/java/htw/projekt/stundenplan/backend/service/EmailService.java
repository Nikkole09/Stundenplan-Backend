package htw.projekt.stundenplan.backend.service;


/**
 * Definiert, wie die Bestätigungs-E-Mail nach der Registrierung verschickt wird.
 *
 * @author: Maeva Nguemezi
 */

public interface EmailService {
    void sendBestaetigungsMail(String email, String name, String token);
}