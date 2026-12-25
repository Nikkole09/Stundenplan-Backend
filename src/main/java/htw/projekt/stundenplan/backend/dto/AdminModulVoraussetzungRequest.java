package htw.projekt.stundenplan.backend.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

/**
 * Request zum Erstellen und Bearbeiten von Modulvoraussetzungen.
 */
public record AdminModulVoraussetzungRequest(

        // Art der Voraussetzung: NV, EV oder LP.
        @NotNull(message = "Der Voraussetzungstyp ist erforderlich.")
        @Pattern(
                regexp = "NV|EV|LP",
                message = "Der Voraussetzungstyp muss NV, EV oder LP sein."
        )
        String voraussetzungTyp,

        // ID des vorausgesetzten Moduls bei NV und EV.
        @Positive(message = "Die Modul-ID muss positiv sein.")
        Long vorausgesetztesModulId,

        // Erforderliche Leistungspunkte bei LP.
        @Positive(message = "Die Leistungspunkte müssen positiv sein.")
        Integer mindestLp,

        // Optionale Fachsemestergrenze bei LP.
        @Positive(message = "Die Fachsemestergrenze muss positiv sein.")
        Integer bisSemester

) {
}