package htw.projekt.stundenplan.backend.dto.semesterplan;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;

// Enthält die Daten zum Speichern des persönlichen Semesterplans.
public record SemesterplanSaveRequest(

        @NotNull
        List<@NotNull @Valid SemesterEintrag> semester

) {

    // Ein persönliches Semester mit den zugeordneten Modulen.
    public record SemesterEintrag(

            @NotNull
            @Positive
            Integer semesterNr,

            @NotNull
            List<@NotNull @Positive Long> modulIds

    ) {
    }
}