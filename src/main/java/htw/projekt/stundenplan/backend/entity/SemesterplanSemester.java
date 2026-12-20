package htw.projekt.stundenplan.backend.entity;

import jakarta.persistence.*;

/**
 * Speichert ein persönliches Semester unabhängig
 * von den zugeordneten Modulen.
 */
@Entity
@Table(
    name = "semesterplan_semester",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_semesterplan_benutzer_semester",
            columnNames = {"benutzer_id", "semester_nr"}
        )
    }
)
public class SemesterplanSemester {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Ordnet das persönliche Semester einer Studentin zu.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "benutzer_id", nullable = false)
    private Benutzerkonto benutzer;

    @Column(name = "semester_nr", nullable = false)
    private Integer semesterNr;

    // Wird von JPA benötigt.
    protected SemesterplanSemester() {
    }

    public SemesterplanSemester(
            Benutzerkonto benutzer,
            Integer semesterNr) {

        if (benutzer == null) {
            throw new IllegalArgumentException(
                "Das Benutzerkonto darf nicht fehlen."
            );
        }

        if (semesterNr == null || semesterNr < 1) {
            throw new IllegalArgumentException(
                "Die Semesterzahl muss mindestens 1 sein."
            );
        }

        this.benutzer = benutzer;
        this.semesterNr = semesterNr;
    }

    public Long getId() {
        return id;
    }

    public Benutzerkonto getBenutzer() {
        return benutzer;
    }

    public Integer getSemesterNr() {
        return semesterNr;
    }
}