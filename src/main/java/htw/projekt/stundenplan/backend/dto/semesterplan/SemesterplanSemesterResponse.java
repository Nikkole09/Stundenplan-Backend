package htw.projekt.stundenplan.backend.dto.semesterplan;

import htw.projekt.stundenplan.backend.dto.dashboard.DashboardModule;

import java.util.List;

// Enthält ein persönliches Semester mit seinen eingeplanten Modulen.
public record SemesterplanSemesterResponse(

        Integer semesterNr,
        String zeitraum,
        List<DashboardModule> modules

) {
}