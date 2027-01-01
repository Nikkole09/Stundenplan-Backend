package htw.projekt.stundenplan.backend.service;

import htw.projekt.stundenplan.backend.enums.Studientempo;

// Enthält die Einstellungen für die automatische Semesterplanung.
public record Planungskonfiguration(Studientempo studientempo, Integer maximaleLp) {
    public static final int MIN_LP = 15;
    public static final int MAX_LP = 60;

    public Planungskonfiguration{
        if(studientempo == null){
            throw new IllegalArgumentException(
                "Bitte wähle ein Studientempo aus."
            );
        }

        // Standardwert verwenden, wenn keine individuelle Grenze vorliegt.
        if (maximaleLp == null) {
            maximaleLp = studientempo.getStandardLp();
        }

        // Individuelle LP-Obergrenze überprü­fen.
        if (maximaleLp < MIN_LP || maximaleLp > MAX_LP) {
            throw new IllegalArgumentException(
                "Die LP-Obergrenze muss zwischen 15 und 60 LP liegen."
            );
        }
    }
}
