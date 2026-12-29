package htw.projekt.stundenplan.backend.dto.semesterplan;

// Beschreibt einen Planungskonflikt eines eingeplanten Moduls.
public record SemesterplanPlanungshinweis(
    Long modulId,
    Integer semesterNr,
    String typ,
    String begruendung,
    Integer erforderlicheLp,
    Integer erreichteLp,
    Integer fehlendeLp
) {
}
