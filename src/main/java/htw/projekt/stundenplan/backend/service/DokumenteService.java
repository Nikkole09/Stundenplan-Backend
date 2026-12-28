package htw.projekt.stundenplan.backend.service;

import htw.projekt.stundenplan.backend.dto.dashboard.DashboardModule;
import htw.projekt.stundenplan.backend.dto.semesterplan.SemesterplanResponse;
import htw.projekt.stundenplan.backend.dto.semesterplan.SemesterplanSemesterResponse;
import htw.projekt.stundenplan.backend.entity.Benutzerkonto;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Baut die PDFs für den Dokumenten-Download.
 * Die Daten kommen aus dem Dashboard und dem Semesterplan, damit in der PDF immer das aktuelle steht.
 *
 * @author: Maeva Nguemezi
 */
@Service
public class DokumenteService {

    private final DashboardService dashboardService;
    private final SemesterplanService semesterplanService;

    public DokumenteService(DashboardService dashboardService,
                            SemesterplanService semesterplanService) {
        this.dashboardService = dashboardService;
        this.semesterplanService = semesterplanService;
    }

    // Baut die Studienfortschritt-PDF mit Modulen, Status, LP und Noten.
    public byte[] studienfortschrittPdf(Benutzerkonto user) throws IOException {
        List<DashboardModule> module = dashboardService.loadModules(user);
        int erreichteLp = dashboardService.calculateCompletedEcts(module);
        Integer gesamtLp = user.getStudienordnung() == null
                ? null : user.getStudienordnung().getGesamtEcts();
        BigDecimal durchschnitt = dashboardService.calculateWeightedAverage(module);

        try (PDDocument dokument = new PDDocument()) {
            Pdf pdf = new Pdf(dokument);
            pdf.kopf(user, "Studienfortschritt");
            pdf.tabelleKopf();

            for (DashboardModule modul : module) {
                pdf.modulZeile(modul);
            }

            pdf.abstand(16);
            pdf.zeile("Erreichte LP: " + erreichteLp
                    + (gesamtLp == null ? "" : " von " + gesamtLp), true);
            pdf.zeile("Notendurchschnitt: " + noteText(durchschnitt), true);

            return pdf.fertig();
        }
    }

    // Baut die Semesterplan-PDF aus dem zuletzt gespeicherten Plan.
    public byte[] semesterplanPdf(Benutzerkonto user) throws IOException {
        SemesterplanResponse plan = semesterplanService.ladeSemesterplan(user);

        try (PDDocument dokument = new PDDocument()) {
            Pdf pdf = new Pdf(dokument);
            pdf.kopf(user, "Semesterplan");

            if (plan.semester() == null || plan.semester().isEmpty()) {
                pdf.zeile("Es ist noch kein Semesterplan gespeichert.", false);
            } else {
                for (SemesterplanSemesterResponse semester : plan.semester()) {
                    String titel = semester.semesterNr() + ". Semester";
                    if (semester.zeitraum() != null && !semester.zeitraum().isBlank()) {
                        titel = titel + " (" + semester.zeitraum() + ")";
                    }
                    pdf.abstand(10);
                    pdf.zeile(titel, true);
                    pdf.tabelleKopf();

                    if (semester.modules() == null || semester.modules().isEmpty()) {
                        pdf.zeile("Keine Module eingeplant.", false);
                    } else {
                        for (DashboardModule modul : semester.modules()) {
                            pdf.modulZeile(modul);
                        }
                    }
                }
            }

            return pdf.fertig();
        }
    }

    // Macht aus dem Status einen lesbaren Text.
    private static String statusText(String status) {
        if (status == null) {
            return "Offen";
        }
        return switch (status) {
            case "BESTANDEN" -> "Bestanden";
            case "BELEGT" -> "Belegt";
            case "DURCHGEFALLEN" -> "Durchgefallen";
            default -> "Offen";
        };
    }

    // Note mit Komma anzeigen, zum Beispiel 1,7 statt 1.7.
    private static String noteText(BigDecimal note) {
        if (note == null) {
            return "-";
        }
        return note.toPlainString().replace('.', ',');
    }

    // Kleine Hilfe zum Schreiben in die PDF, mit Seitenwechsel.
    private static class Pdf {

        private static final float LINKS = 50;
        private static final float OBEN = 790;
        private static final float UNTEN = 60;

        private final PDDocument dokument;
        private PDPageContentStream seite;
        private float y;

        Pdf(PDDocument dokument) throws IOException {
            this.dokument = dokument;
            neueSeite();
        }

        private void neueSeite() throws IOException {
            if (seite != null) {
                seite.close();
            }
            PDPage neueSeite = new PDPage(PDRectangle.A4);
            dokument.addPage(neueSeite);
            seite = new PDPageContentStream(dokument, neueSeite);
            y = OBEN;
        }

        // Titel, Name, StuPO und Datum oben auf der ersten Seite.
        void kopf(Benutzerkonto user, String titel) throws IOException {
            schreiben(titel, true, 20, LINKS);
            y = y - 26;
            schreiben(user.getName(), false, 12, LINKS);
            y = y - 18;
            String stupo = user.getStudienordnung() == null
                    ? "-" : user.getStudienordnung().getName();
            schreiben("StuPO: " + stupo, false, 12, LINKS);
            y = y - 18;
            String datum = LocalDate.now()
                    .format(DateTimeFormatter.ofPattern("dd.MM.yyyy"));
            schreiben("Erstellt am: " + datum, false, 12, LINKS);
            y = y - 30;
        }

        void tabelleKopf() throws IOException {
            spalten(new String[]{"Nummer", "Modul", "Status", "LP", "Note"}, true);
            y = y - 6;
        }

        void modulZeile(DashboardModule modul) throws IOException {
            spalten(new String[]{
                    modul.nummer(),
                    kurz(modul.name()),
                    statusText(modul.status()),
                    modul.ects() == null ? "-" : String.valueOf(modul.ects()),
                    noteText(modul.note())
            }, false);
        }

        void zeile(String text, boolean fett) throws IOException {
            if (y < UNTEN) {
                neueSeite();
            }
            schreiben(text, fett, 11, LINKS);
            y = y - 18;
        }

        void abstand(float hoehe) {
            y = y - hoehe;
        }

        private void spalten(String[] texte, boolean fett) throws IOException {
            if (y < UNTEN) {
                neueSeite();
            }
            float[] xPositionen = {50, 110, 360, 450, 485};
            for (int i = 0; i < texte.length; i++) {
                schreiben(texte[i], fett, 10, xPositionen[i]);
            }
            y = y - 16;
        }

        private void schreiben(String text, boolean fett, float groesse, float x)
                throws IOException {
            seite.beginText();
            seite.setFont(new PDType1Font(fett
                    ? Standard14Fonts.FontName.HELVETICA_BOLD
                    : Standard14Fonts.FontName.HELVETICA), groesse);
            seite.newLineAtOffset(x, y);
            seite.showText(sauber(text));
            seite.endText();
        }

        // Lange Modulnamen kürzen, damit sie nicht in die nächste Spalte laufen.
        private String kurz(String text) {
            if (text == null) {
                return "-";
            }
            return text.length() > 48 ? text.substring(0, 45) + "..." : text;
        }

        // Zeichen ersetzen, die die PDF-Schrift nicht kann.
        private String sauber(String text) {
            if (text == null) {
                return "-";
            }
            return text.replace("–", "-")
                    .replace("—", "-")
                    .replace("„", "\"")
                    .replace("“", "\"")
                    .replace("…", "...");
        }

        byte[] fertig() throws IOException {
            seite.close();
            ByteArrayOutputStream ausgabe = new ByteArrayOutputStream();
            dokument.save(ausgabe);
            return ausgabe.toByteArray();
        }
    }
}