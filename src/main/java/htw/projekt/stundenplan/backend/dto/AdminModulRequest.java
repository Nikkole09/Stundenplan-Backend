package htw.projekt.stundenplan.backend.dto;

import htw.projekt.stundenplan.backend.entity.Angebotssemester;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
/**
 * Enthält die Eingabedaten zum Erstellen
 * und Bearbeiten eines Moduls.
 */
public record AdminModulRequest(

    @NotNull(message = "Die Studienordnung ist erforderlich.")
    @Positive
    Long studienordnungId,

    @NotBlank(message = "Die Modulnummer ist erforderlich.")
    @Size(max = 20)
    String nummer,

    @NotBlank(message = "Der Modulname ist erforderlich.")
    String name,

    @NotNull(message = "Das Fachsemester ist erforderlich.")
    @PositiveOrZero(message = "Das Fachsemester darf nicht negativ sein.")
    Integer semester,

    @NotBlank(message = "Der Modultyp ist erforderlich.")
    @Size(max = 10)
    String modulTyp,

    @NotNull(message = "Die Leistungspunkte sind erforderlich.")
    @Positive(message = "Die Leistungspunkte müssen größer als 0 sein.")
   Integer ects,

@NotNull(message = "Das Angebotssemester ist erforderlich.")
Angebotssemester angebotssemester

) {}