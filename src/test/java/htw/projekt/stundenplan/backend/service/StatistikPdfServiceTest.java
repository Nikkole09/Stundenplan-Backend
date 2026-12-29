package htw.projekt.stundenplan.backend.service;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import htw.projekt.stundenplan.backend.dto.ModulStatistikDTO;
import htw.projekt.stundenplan.backend.dto.SemesterStatistikDTO;
import htw.projekt.stundenplan.backend.dto.StatistikDTO;
import htw.projekt.stundenplan.backend.entity.Studienordnung;
import htw.projekt.stundenplan.backend.repository.StudienordnungRepository;

@ExtendWith(MockitoExtension.class)
class StatistikPdfServiceTest {

    @Mock
    private StatistikService statistikService;

    @Mock
    private ModulStatistikService modulStatistikService;

    @Mock
    private StudienordnungRepository studienordnungRepository;

    private StatistikPdfService service;

    @BeforeEach
    void vorbereiten() {
        service = new StatistikPdfService(
                statistikService,
                modulStatistikService,
                studienordnungRepository
        );
    }

    @Test
    void allgemeineStatistikWirdAlsPdfErstellt() throws IOException {

        // Testdaten werden hier  vorbereitet
        SemesterStatistikDTO semester
                = new SemesterStatistikDTO(1, 80.0, 90.0, 15);

        StatistikDTO statistik
                = new StatistikDTO("WiSe 2025/26", 80.0, List.of(semester));

        when(statistikService.getStatistik("WiSe 2025/26"))
                .thenReturn(statistik);

        // PDF wird erstellt
        byte[] pdf = service.erstelleStatistikPdf("WiSe 2025/26");

        // Inhalt der PDF wird überprüft
        try (PDDocument dokument = Loader.loadPDF(pdf)) {
            String text = new PDFTextStripper().getText(dokument);

            assertThat(text).contains("Allgemeine Statistik");
            assertThat(text).contains("WiSe 2025/26");
            assertThat(text).contains("80,0 %");
            assertThat(text).contains("90,0 %");
            assertThat(text).contains("Personen: 15");
        }
    }

    @Test
void modulstatistikWirdAlsPdfErstellt() throws IOException {

    // Testdaten werden hier vorbereitet
    Studienordnung ordnung = new Studienordnung(
            "08/24", "StuPO 2024", 6, 180);

    ModulStatistikDTO modul = new ModulStatistikDTO(
            "B11", "Programmieren 1", 1, 42,
            new BigDecimal("2.1"));

    when(studienordnungRepository.findById(1L))
            .thenReturn(Optional.of(ordnung));

    when(modulStatistikService.getModulstatistik(1L, 1))
            .thenReturn(List.of(modul));

    // PDF wird erstellt
    byte[] pdf = service.erstelleModulstatistikPdf(1L, 1);

    // Inhalt der PDF wird überprüft
    try (PDDocument dokument = Loader.loadPDF(pdf)) {
        String text = new PDFTextStripper().getText(dokument);

        assertThat(text).contains("Modulstatistik");
        assertThat(text).contains("08/24");
        assertThat(text).contains("1. Fachsemester");
        assertThat(text).contains("B11");
        assertThat(text).contains("Programmieren 1");
        assertThat(text).contains("42 bestanden");
        assertThat(text).contains("2,1");
    }
}
@Test
void beiFehlendenDatenWirdEinHinweisAngezeigt() throws IOException {

    // Testdaten werden hier vorbereitet
    StatistikDTO statistik =
            new StatistikDTO("WiSe 2099/00", 0.0, List.of());

    when(statistikService.getStatistik("WiSe 2099/00"))
            .thenReturn(statistik);

    // PDF wird erstellt
    byte[] pdf = service.erstelleStatistikPdf("WiSe 2099/00");

    // Inhalt der PDF wird überprüft
    try (PDDocument dokument = Loader.loadPDF(pdf)) {
        String text = new PDFTextStripper().getText(dokument);

        assertThat(text).contains("Noch keine Daten vorhanden");
        assertThat(text).doesNotContain("Durchschnittlicher Studienfortschritt");
    }
}
}
