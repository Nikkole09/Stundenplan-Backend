package htw.projekt.stundenplan.backend.dto.profil;


//Daten zum ändern des Passwortes
public record PasswortAendernRequest(
        String aktuellesPasswort,
        String neuesPasswort,
        String passwortBestaetigung
) {}