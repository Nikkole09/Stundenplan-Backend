/**
 * Entity für ein Benutzerkonto der Studienplan-Anwendung
 * Bilden die Tabelle "Benutzerkonto" ab.
 *
 * @author : Israa Alnaddaf
 */
package htw.projekt.stundenplan.backend.entity;

import jakarta.persistence.*;
import htw.projekt.stundenplan.backend.enums.Rolle;

import java.time.LocalDateTime;

@Entity
@Table(name = "Benutzerkonto")
public class Benutzerkonto {
    @Id // Eindeuiger Primärschlüssel
    @GeneratedValue(strategy = GenerationType.IDENTITY) // Die Datenbank erzeugt die ID
    private Long id; // Primärschlüssel der Klasse

    // Beschreibung der Datenbanksplate
    @Column(nullable = false, columnDefinition = "TEXT")
    private String name;

    @Column (nullable = false, unique = true, columnDefinition = "TEXT")
    private String email;

    @Column (name = "password_hash", nullable = false, columnDefinition = "TEXT")
    private String passwordHash;

    // Enum wird als Text gespeichert
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Rolle rolle;

    @ManyToOne(fetch = FetchType.LAZY) // Viele Eintrage gehören zu einem Eintrag
    @JoinColumn(name = "studienordnung_id") // Fremdschlüssel zur anderen Tabelle
    private Studienordnung studienordnung;
    @Column(nullable = false)
    private boolean aktiv = true;

    @Column(name = "bestaetigungs_token", columnDefinition = "TEXT")
    private String bestaetigungsToken;

    @Column(name = "token_ablaufzeit")
    private LocalDateTime tokenAblaufzeit;

    @Column(name = "passwort_aendern_pflicht", nullable = false)
    private boolean passwortAendernPflicht = false;


    @Column(name = "studienjahrgang", columnDefinition = "TEXT")
    private String studienjahrgang;

    // Speichert das Profilbild und  Bildtyp ab .
    @Column(name = "profilbild", columnDefinition = "bytea")
    private byte[] profilbild;

    @Column(name = "profilbild_content_type")
    private String profilbildContentType;




    // Speichert als (true) oder (false), ob die Studentin 
    // die Willkommens-Box auf dem Dashboard schon erledigt hat.
    // Standard ist false (sie muss die Box also noch sehen).
    @Column(name = "dashboard_onboarding_done", nullable = false)
    private boolean dashboardOnboardingDone = false;


     //Prüft, ob das Onboarding schon fertig ist. 
     //Gibt true zurück, wenn die Willkommens-Box nicht mehr angezeigt werden soll.
    public boolean isDashboardOnboardingDone() {
        return dashboardOnboardingDone;
    }


      //Speichert den neuen Status ab (z.B. auf true, wenn sie auf einen Button geklickt hat).
    public void setDashboardOnboardingDone(boolean dashboardOnboardingDone) {
        this.dashboardOnboardingDone = dashboardOnboardingDone;
    }


    protected Benutzerkonto() { // JPA benötigt diesen leeren Konstruktor
    }

    public Benutzerkonto(String name, String email, String passwordHash, Rolle rolle, Studienordnung studienordnung, String studienjahrgang) {
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
        this.rolle = rolle;
        this.studienordnung = studienordnung;
        this.studienjahrgang = studienjahrgang;
    }

    // Getter: Diese Methoden lesen Werte aus dem Objekt aus
    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    // Speichert den neuen Namen, wenn die Studentin ihn im Profil ändert
    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Rolle getRolle() {
        return rolle;
    }

    public Studienordnung getStudienordnung() {
        return studienordnung;
    }

    public String getStudienjahrgang() {return studienjahrgang;}

    public boolean getAktiv() {
        return aktiv;
    }

    public void setAktiv(boolean aktiv) {
        this.aktiv = aktiv;
    }

    public String getBestaetigungsToken() {
        return bestaetigungsToken;
    }

    public void setBestaetigungsToken(String bestaetigungsToken) {
        this.bestaetigungsToken = bestaetigungsToken;
    }

    public LocalDateTime getTokenAblaufzeit() {
        return tokenAblaufzeit;
    }

    public void setTokenAblaufzeit(LocalDateTime tokenAblaufzeit) {
        this.tokenAblaufzeit = tokenAblaufzeit;
    }

    public boolean getPasswortAendernPflicht() {
        return passwortAendernPflicht;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public void setPasswortAendernPflicht(boolean passwortAendernPflicht) {
        this.passwortAendernPflicht = passwortAendernPflicht;
    }

    // Gibt die gespeicherten Bilddaten zurück.
    public byte[] getProfilbild() {
    return profilbild;
    }

    // Gibt den Bildtyp zurück, zum Beispiel image/png oder image/jpeg.
    public String getProfilbildContentType() {
    return profilbildContentType;
    }
    // Übernimmt die Bilddaten und das Dateiformat für das Profil..
    public void setProfilbild(byte[] profilbild, String contentType) {
    this.profilbild = profilbild;
    this.profilbildContentType = contentType;
    }

}