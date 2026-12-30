package htw.projekt.stundenplan.backend.service;

import htw.projekt.stundenplan.backend.dto.dashboard.DashboardModule;
import htw.projekt.stundenplan.backend.dto.semesterplan.SemesterplanResponse;
import htw.projekt.stundenplan.backend.dto.semesterplan.SemesterplanSemesterResponse;
import htw.projekt.stundenplan.backend.entity.Benutzerkonto;
import htw.projekt.stundenplan.backend.entity.Studienordnung;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DokumenteServiceTest {

    private DashboardService dashboardService;
    private SemesterplanService semesterplanService;
    private DokumenteService dokumenteService;
    private Benutzerkonto benutzerin;

    // Laeuft vor jedem Test.
    // Erstellt Fake-Services (Mocks) und eine Fake-Studentin,
    // damit kein echter Server und keine Datenbank gebraucht werden.
    @BeforeEach
    void setUp() {
        dashboardService = mock(DashboardService.class);
        semesterplanService = mock(SemesterplanService.class);
        dokumenteService = new DokumenteService(
                dashboardService, semesterplanService
        );

        // Fake-Studienordnung: Name 08/2024, insgesamt 180 LP.
        Studienordnung ordnung = mock(Studienordnung.class);
        when(ordnung.getName()).thenReturn("08/2024");
        when(ordnung.getGesamtEcts()).thenReturn(180);

        // Fake-Studentin mit Name und der Studienordnung von oben.
        benutzerin = mock(Benutzerkonto.class);
        when(benutzerin.getName()).thenReturn("Teststudentin");
        when(benutzerin.getStudienordnung()).thenReturn(ordnung);
    }

    // Baut ein Test-Modul: Programmierung 1, bestanden, Note 1,7, 6 LP.
    // Wird in den Tests unten benutzt, damit man es nicht 3-mal schreiben muss.
    private DashboardModule erstelleModul() {
        return new DashboardModule(
                10L, "B11", "Programmierung 1", 6, 1,
                "BESTANDEN", new BigDecimal("1.7"),
                List.of(), List.of()
        );
    }

    // Oeffnet die fertige PDF und liest den ganzen Text daraus.
    // So kann der Test pruefen, ob zum Beispiel der Modulname drinsteht.
    private String pdfText(byte[] pdf) throws Exception {
        try (PDDocument dokument = Loader.loadPDF(pdf)) {
            return new PDFTextStripper().getText(dokument);
        }
    }

    // Prueft, ob das Ergebnis ueberhaupt eine PDF ist.
    // Jede PDF-Datei faengt mit den Zeichen %PDF an.
    private void pruefeIstPdf(byte[] pdf) {
        assertNotNull(pdf);
        assertTrue(pdf.length > 0);
        String anfang = new String(pdf, 0, 4, StandardCharsets.US_ASCII);
        assertEquals("%PDF", anfang);
    }

    // Test 1: Studienfortschritt-PDF.
    // Der DashboardService gibt ein bestandenes Modul zurueck,
    // 6 erreichte LP und Durchschnitt 1,7.
    // Geprueft wird: PDF kommt raus und Titel, Name, Modul,
    // Status, LP und Note stehen drin.
    @Test
    void studienfortschrittPdfEnthaeltModuleUndLp() throws Exception {

        List<DashboardModule> module = List.of(erstelleModul());

        // Dem Fake-Service sagen, was er zurueckgeben soll.
        when(dashboardService.loadModules(benutzerin))
                .thenReturn(module);
        when(dashboardService.calculateCompletedEcts(module))
                .thenReturn(6);
        when(dashboardService.calculateWeightedAverage(module))
                .thenReturn(new BigDecimal("1.7"));

        // Jetzt die echte Methode aufrufen, die getestet wird.
        byte[] pdf = dokumenteService.studienfortschrittPdf(benutzerin);

        pruefeIstPdf(pdf);

        String text = pdfText(pdf);
        assertTrue(text.contains("Studienfortschritt"));
        assertTrue(text.contains("Teststudentin"));
        assertTrue(text.contains("Programmierung 1"));
        assertTrue(text.contains("Bestanden"));
        assertTrue(text.contains("Erreichte LP: 6 von 180"));
        // Note steht mit Komma in der PDF, also 1,7 statt 1.7.
        assertTrue(text.contains("Notendurchschnitt: 1,7"));
    }

    // Test 2: Semesterplan-PDF mit gespeichertem Plan.
    // Der SemesterplanService gibt einen Plan mit 1. Semester
    // und einem Modul zurueck.
    // Geprueft wird: PDF kommt raus und Semester und Modul stehen drin.
    @Test
    void semesterplanPdfEnthaeltSemesterUndModule() throws Exception {

        SemesterplanResponse plan = new SemesterplanResponse(
                null, "08/24", "WiSe 2024/25", 180,
                List.of(new SemesterplanSemesterResponse(
                        1, "WiSe 2024/25", List.of(erstelleModul())
                ))
        );

        when(semesterplanService.ladeSemesterplan(benutzerin))
                .thenReturn(plan);

        byte[] pdf = dokumenteService.semesterplanPdf(benutzerin);

        pruefeIstPdf(pdf);

        String text = pdfText(pdf);
        assertTrue(text.contains("Semesterplan"));
        assertTrue(text.contains("1. Semester"));
        assertTrue(text.contains("Programmierung 1"));
    }

    // Test 3: Semesterplan-PDF ohne gespeicherten Plan.
    // Die Semester-Liste ist leer, also hat die Studentin
    // noch nie einen Plan gespeichert.
    // Geprueft wird: Kein Absturz, und in der PDF steht der Satz,
    // dass noch kein Semesterplan gespeichert ist.
    @Test
    void semesterplanPdfOhneGespeichertenPlan() throws Exception {

        SemesterplanResponse plan = new SemesterplanResponse(
                null, "08/24", "WiSe 2024/25", 180, List.of()
        );

        when(semesterplanService.ladeSemesterplan(benutzerin))
                .thenReturn(plan);

        byte[] pdf = dokumenteService.semesterplanPdf(benutzerin);

        pruefeIstPdf(pdf);
        assertTrue(pdfText(pdf).contains(
                "Es ist noch kein Semesterplan gespeichert."
        ));
    }
}