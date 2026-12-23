package htw.projekt.stundenplan.backend.dto;

/**
 * Response zur Anzeige gespeicherter Modulvoraussetzungen
 * im Admin-Bereich.
 */
public record AdminModulVoraussetzungResponse(

        // Eindeutige ID einer LP-Voraussetzung.
        Long lpVoraussetzungId,

        // Modul, für das die Voraussetzung gilt.
        Long modulId,

        // Art der Voraussetzung: NV, EV oder LP.
        String voraussetzungTyp,

        // Informationen zum vorausgesetzten Modul.
        Long vorausgesetztesModulId,
        String vorausgesetzteModulnummer,
        String vorausgesetzterModulname,

        // Informationen zur LP-Voraussetzung.
        Integer mindestLp,
        Integer bisSemester

) {
}