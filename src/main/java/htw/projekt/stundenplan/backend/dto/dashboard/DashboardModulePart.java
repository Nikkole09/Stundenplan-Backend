package htw.projekt.stundenplan.backend.dto.dashboard;

/**
 * Ein Teilmodul innerhalb eines Hauptmoduls.
 *
 * Beispiel:
 * B34.1 – Softwareentwicklungsprojekt
 */
public record DashboardModulePart(
        String nummer,
        String name
) {
}