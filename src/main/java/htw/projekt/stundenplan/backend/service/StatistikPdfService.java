package htw.projekt.stundenplan.backend.service;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Service;

@Service
public class StatistikPdfService {

    private final StatistikService statistikService;
    private final ModulStatistikService modulStatistikService;

    // Spring übergibt beide Services für die Statistik
    public StatistikPdfService(
            StatistikService statistikService,
            ModulStatistikService modulStatistikService) {

        this.statistikService = statistikService;
        this.modulStatistikService = modulStatistikService;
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
}
