package htw.projekt.stundenplan.backend.dto.semesterplan;

import htw.projekt.stundenplan.backend.dto.dashboard.DashboardUser;

import java.util.List;

// Enthält alle Daten für den persönlichen Semesterplan.
public record SemesterplanResponse(

        DashboardUser user,
        String studienordnung,
        String studienbeginn,
        Integer totalEcts,
        List<SemesterplanSemesterResponse> semester

) {
}