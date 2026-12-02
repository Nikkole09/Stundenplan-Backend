package htw.projekt.stundenplan.backend.dto.dashboard;

import java.math.BigDecimal;

/**
 * Daten zum Ändern eines Modulstatus
 * Beispiel:
 * status: "bestanden"
 * note: 1.3
*/
public record ModuleStatusRequest(String status, BigDecimal note) {
}
