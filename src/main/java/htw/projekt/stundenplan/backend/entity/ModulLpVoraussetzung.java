package htw.projekt.stundenplan.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Entity für Leistungspunkte-Voraussetzungen eines Moduls.
 */
@Entity
@Table(name = "modul_lp_voraussetzung")
public class ModulLpVoraussetzung {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Modul, für das die LP-Voraussetzung gilt.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "modul_id", nullable = false)
    private Modul modul;

    // Mindestanzahl der erforderlichen Leistungspunkte.
    @Column(name = "mindest_lp", nullable = false)
    private Integer mindestLp;

    // Optionale Grenze für die berücksichtigten Fachsemester.
    @Column(name = "bis_semester")
    private Integer bisSemester;

    protected ModulLpVoraussetzung() {
        // Wird von JPA benötigt.
    }

    public ModulLpVoraussetzung(
            Modul modul,
            Integer mindestLp,
            Integer bisSemester) {

        this.modul = modul;
        this.mindestLp = mindestLp;
        this.bisSemester = bisSemester;
    }

    public Long getId() {
        return id;
    }

    public Modul getModul() {
        return modul;
    }

    public Integer getMindestLp() {
        return mindestLp;
    }

    public void setMindestLp(Integer mindestLp) {
        this.mindestLp = mindestLp;
    }

    public Integer getBisSemester() {
        return bisSemester;
    }

    public void setBisSemester(Integer bisSemester) {
        this.bisSemester = bisSemester;
    }
}