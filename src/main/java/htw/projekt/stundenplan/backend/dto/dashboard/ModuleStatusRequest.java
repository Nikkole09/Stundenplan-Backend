package htw.projekt.stundenplan.backend.dto.dashboard;

import java.math.BigDecimal;

/**
 * Daten zum Ändern eines Modulstatus
 * Beispiel:
 * status: "bestanden"
 * note: 1.3
*/
public class ModuleStatusRequest {
    private String status;
    private BigDecimal note;
}
