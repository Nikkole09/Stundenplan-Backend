package htw.projekt.stundenplan.backend.service;

public interface EmailService {
    void sendeBestaetigungsMail(String email, String token);
}
