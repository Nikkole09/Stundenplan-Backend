package htw.projekt.stundenplan.backend.dto.semesterplan;

// Beschreibt eine fehlende Voraussetzung im persönlichen Semesterplan.
public record SemesterplanVoraussetzungshinweis(
    Long modulId,
    Integer semesterNr,
    String typ,
    String begruendung,
    Integer erforderlicheLp,
    Integer erreichteLp,
    Integer fehlendeLp
) {
}
