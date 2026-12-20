package htw.projekt.stundenplan.backend.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SemesterzeitraumTest {

    @Test
    void wintersemesterWirdRichtigBerechnet() {

        assertEquals(
            "WiSe 2024/25",
            Semesterzeitraum.berechnen("WiSe 2024/25", 1)
        );

        assertEquals(
            "SoSe 2025",
            Semesterzeitraum.berechnen("WiSe 2024/25", 2)
        );

        assertEquals(
            "WiSe 2025/26",
            Semesterzeitraum.berechnen("WiSe 2024/25", 3)
        );
    }

    @Test
    void sommersemesterWirdRichtigBerechnet() {

        assertEquals(
            "SoSe 2025",
            Semesterzeitraum.berechnen("SoSe 2025", 1)
        );

        assertEquals(
            "WiSe 2025/26",
            Semesterzeitraum.berechnen("SoSe 2025", 2)
        );
    }

    @Test
    void semesterAusserhalbDerRegelstudienzeitSindMoeglich() {

        assertEquals(
            "SoSe 2024",
            Semesterzeitraum.berechnen("WiSe 2020/21", 8)
        );
    }

    @Test
    void ungueltigeSemesterzahlWirdAbgelehnt() {

        assertThrows(
            IllegalArgumentException.class,
            () -> Semesterzeitraum.berechnen("WiSe 2024/25", 0)
        );
    }

    @Test
    void ungueltigerStudienjahrgangWirdAbgelehnt() {

        assertThrows(
            IllegalArgumentException.class,
            () -> Semesterzeitraum.berechnen("2024", 1)
        );
    }
}