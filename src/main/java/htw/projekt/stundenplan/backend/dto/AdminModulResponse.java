package htw.projekt.stundenplan.backend.dto;

import htw.projekt.stundenplan.backend.entity.Angebotssemester;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Enthält die Moduldaten für die administrative Modulübersicht.
 */
@Schema(description = "Moduldaten für die Admin-Verwaltung")
public record AdminModulResponse(

        @Schema(description = "Modul-ID", example = "1")
        Long id,

        @Schema(description = "Modulnummer", example = "B11")
        String nummer,

        @Schema(description = "Modulname", example = "Programmieren 1")
        String name,

        @Schema(description = "Fachsemester", example = "1")
        Integer semester,

        @Schema(description = "Modultyp", example = "P")
        String modulTyp,

        @Schema(description = "Leistungspunkte", example = "6")
        Integer ects,

        @Schema(description = "ID der Studienordnung", example = "1")
        Long studienordnungId,

      @Schema(description = "Kennung der StuPO", example = "08/24")
String studienordnungKennung,

@Schema(description = "Angebotssemester", example = "WINTERSEMESTER")
Angebotssemester angebotssemester

) {}
