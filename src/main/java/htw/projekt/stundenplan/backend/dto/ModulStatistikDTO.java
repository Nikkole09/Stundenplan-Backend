package htw.projekt.stundenplan.backend.dto;

import java.math.BigDecimal;

//hier sind die Daten für die Statistik eines Moduls gespeichert
public record ModulStatistikDTO(
        String nummer,
        String name,
        Integer semester,
        long anzahlBestanden,
        BigDecimal durchschnittsnote
) {}