package htw.projekt.stundenplan.backend.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Service;

import htw.projekt.stundenplan.backend.dto.ModulStatistikDTO;
import htw.projekt.stundenplan.backend.dto.SemesterStatistikDTO;
import htw.projekt.stundenplan.backend.dto.StatistikDTO;
import htw.projekt.stundenplan.backend.repository.StudienordnungRepository;

@Service
public class StatistikPdfService {

    private final StatistikService statistikService;
    private final ModulStatistikService modulStatistikService;
    private final StudienordnungRepository studienordnungRepository;

    // Spring übergibt beide Services für die Statistik
    public StatistikPdfService(
            StatistikService statistikService,
            ModulStatistikService modulStatistikService,
            StudienordnungRepository studienordnungRepository) {

        this.statistikService = statistikService;
        this.modulStatistikService = modulStatistikService;
        this.studienordnungRepository = studienordnungRepository;
    }

    // Hier werden Titel und Datum in die PDF geschrieben
    private void schreibeKopfzeile(
            PDPageContentStream inhalt,
            String titel) throws IOException {

        String datum = LocalDate.now()
                .format(DateTimeFormatter.ofPattern("dd.MM.yyyy"));

        inhalt.beginText();
        inhalt.setFont(new PDType1Font(
                Standard14Fonts.FontName.HELVETICA_BOLD), 20);
        inhalt.newLineAtOffset(50, 780);
        inhalt.showText(titel);
        inhalt.endText();

        inhalt.beginText();
        inhalt.setFont(new PDType1Font(
                Standard14Fonts.FontName.HELVETICA), 12);
        inhalt.newLineAtOffset(50, 750);
        inhalt.showText("Datum: " + datum);
        inhalt.endText();
    }

    // Hier werden die Statistikdaten in die PDF geschrieben
    private void schreibeZeile(
            PDPageContentStream inhalt,
            String text,
            float hoehe) throws IOException {

        inhalt.beginText();
        inhalt.setFont(new PDType1Font(
                Standard14Fonts.FontName.HELVETICA), 12);
        inhalt.newLineAtOffset(50, hoehe);
        inhalt.showText(text);
        inhalt.endText();
    }
    
    // Erstellt die PDF für die allgemeine Statistik
    public byte[] erstelleStatistikPdf(String kohorte) throws IOException {

        StatistikDTO statistik = statistikService.getStatistik(kohorte);
        List<String> zeilen = new ArrayList<>();

        // Prüft, ob Statistikdaten vorhanden sind
        if (statistik.semesterListe().isEmpty()) {
            zeilen.add("Noch keine Daten vorhanden");
        } else {

            // Studienfortschritt auf eine Nachkommastelle runden
            String fortschritt = String.format(
                    Locale.GERMANY, "%.1f",
                    statistik.durchschnittFortschritt());

            zeilen.add("Durchschnittlicher Studienfortschritt: "
                    + fortschritt + " %");

            // Hier werden die Werte für jedes Semester eingefügt
            for (SemesterStatistikDTO semester : statistik.semesterListe()) {

                String text = String.format(
                        Locale.GERMANY,
                        "%d. Semester - Fortschritt: %.1f %% - Bestandene Kurse: %.1f %% - Personen: %d",
                        semester.semester(),
                        semester.fortschritt(),
                        semester.bestandeneKurse(),
                        semester.personen());
                        zeilen.addAll(teileTextAuf(text));

            }
        }

        try (PDDocument dokument = new PDDocument(); ByteArrayOutputStream ausgabe = new ByteArrayOutputStream()) {

            schreibeSeiten(dokument, "Allgemeine Statistik",
                    "Kohorte: " + statistik.kohorte(), zeilen);

            dokument.save(ausgabe);
            return ausgabe.toByteArray();
        }
    }

    // Erstellt die PDF für die Modulstatistik
    public byte[] erstelleModulstatistikPdf(
            Long studienordnungId,
            Integer semester) throws IOException {

        // Modulstatistik aus dem Service laden
        List<ModulStatistikDTO> module
                = modulStatistikService.getModulstatistik(
                        studienordnungId, semester);

        try (PDDocument dokument = new PDDocument(); ByteArrayOutputStream ausgabe = new ByteArrayOutputStream()) {

            List<String> zeilen = new ArrayList<>();
                // Kennung der ausgewählten Studienordnung laden
                String kennung = studienordnungRepository
                        .findById(studienordnungId)
                        .orElseThrow()
                        .getKennung();

                // Wenn kein Semester ausgewählt wurde,
                // werden die ersten drei Semester angezeigt
                String semesterText = semester == null
                        ? "1-3"
                        : semester.toString();

                // Ausgewählte Filter in die PDF schreiben
                String filter = "Filter: " + kennung
                + " - Fachsemester " + semesterText;

                if (module.isEmpty()) {
                    zeilen.add("Noch keine Daten vorhanden");
                } else {
    
                    int aktuellesSemester = 0;

                    // Module nach Fachsemester gruppieren
                    for (ModulStatistikDTO modul : module) {

                        if (aktuellesSemester != modul.semester()) {
                            aktuellesSemester = modul.semester();

                            zeilen.add(aktuellesSemester + ". Fachsemester");
                        }

                        // Wenn keine Durchschnittsnote vorhanden ist, wird ein Strich angezeigt
                        String note = modul.durchschnittsnote() == null
                                ? "-"
                                : String.format(Locale.GERMANY, "%.1f",
                                        modul.durchschnittsnote());

                        String text = modul.nummer() + " - "
                                + modul.name() + " - "
                                + modul.anzahlBestanden() + " bestanden - Ø "
                                + note;

                                zeilen.addAll(teileTextAuf(text));
                    }
                }
            schreibeSeiten(dokument, "Modulstatistik", filter, zeilen);

            dokument.save(ausgabe);
            return ausgabe.toByteArray();
        }
    }
    // Lange Texte werden auf mehrere Zeilen verteilt

    private List<String> teileTextAuf(String text) throws IOException {

        List<String> zeilen = new ArrayList<>();
        PDType1Font schrift = new PDType1Font(
                Standard14Fonts.FontName.HELVETICA);

        String zeile = "";

        for (String wort : text.split(" ")) {

            String neueZeile = zeile.isEmpty()
                    ? wort
                    : zeile + " " + wort;

            float breite = schrift.getStringWidth(neueZeile)
                    / 1000 * 12;

            if (breite > 490 && !zeile.isEmpty()) {
                zeilen.add(zeile);
                zeile = wort;
            } else {
                zeile = neueZeile;
            }
        }

        if (!zeile.isEmpty()) {
            zeilen.add(zeile);
        }

        return zeilen;
    }

    // Erstellt  eine neue Seite wenn kein Platz merh da ist 
    private void schreibeSeiten(
            PDDocument dokument,
            String titel,
            String filter,
            List<String> zeilen) throws IOException {

        int index = 0;

        while (index < zeilen.size()) {

            PDPage seite = new PDPage(PDRectangle.A4);
            dokument.addPage(seite);

            try (PDPageContentStream inhalt
                    = new PDPageContentStream(dokument, seite)) {

                schreibeKopfzeile(inhalt, titel);
                schreibeZeile(inhalt, filter, 720);

                float hoehe = 680;

                // Schreibt die Statistikdaten, bis die Seite voll ist
                while (index < zeilen.size() && hoehe >= 50) {
                    schreibeZeile(inhalt, zeilen.get(index), hoehe);
                    hoehe -= 25;
                    index++;
                }
            }
        }
    }
}
