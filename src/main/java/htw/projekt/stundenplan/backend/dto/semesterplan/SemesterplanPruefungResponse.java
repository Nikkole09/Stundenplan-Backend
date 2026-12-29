package htw.projekt.stundenplan.backend.dto.semesterplan;

import java.util.List;

// Enthält alle Planungskonflikte und deren Zusammenfassung.
public record SemesterplanPruefungResponse(
    List<SemesterplanPlanungshinweis> hinweise,
    int anzahlKonflikte,
    boolean hatKonflikte,
    String zusammenfassung
) {
}
