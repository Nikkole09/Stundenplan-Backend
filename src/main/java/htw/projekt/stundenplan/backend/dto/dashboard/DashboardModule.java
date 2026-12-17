/**
 * Sichere API-Daten eines Moduls für das Dashboard.
 * @author Israa Alnaddaf
*/
package htw.projekt.stundenplan.backend.dto.dashboard;

import java.math.BigDecimal;
import java.util.List;

public record DashboardModule(Long id, String nummer, String name,
    Integer ects, Integer semester, String status, BigDecimal note ,
    List<DashboardModulePart> teile, List<Voraussetzung> voraussetzungen) {
        
        // Lesendes Ergebnis einer Modul- oder LP-Voraussetzung.
    public record Voraussetzung(String typ, String beschreibung, boolean erfuellt,
                                Integer erforderlicheLp, Integer erreichteLp) {}
}
