package htw.projekt.stundenplan.backend.util;

import java.time.LocalDate;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Berechnet den Zeitraum eines persönlichen Semesters
 * anhand des Studienbeginns.
 */
public final class Semesterzeitraum {

    private static final Pattern STUDIENBEGINN =
        Pattern.compile(
            "^(WiSe|SoSe)\\s+(\\d{4})(?:/\\d{2,4})?$",
            Pattern.CASE_INSENSITIVE
        );

    private Semesterzeitraum() {
    }

    public static String berechnen(
            String studienjahrgang,
            int semesterNr) {

        if (semesterNr < 1 || studienjahrgang == null) {
            throw new IllegalArgumentException(
                "Studienbeginn oder Semesterzahl ungültig."
            );
        }

        Matcher beginn =
            STUDIENBEGINN.matcher(studienjahrgang.trim());

        if (!beginn.matches()) {
            throw new IllegalArgumentException(
                "Ungültiger Studienjahrgang."
            );
        }

        int startjahr = Integer.parseInt(beginn.group(2));

        // Sommersemester = 0, Wintersemester = 1.
        int startHalbjahr =
            beginn.group(1).equalsIgnoreCase("WiSe") ? 1 : 0;

        // Ermittelt das Halbjahr des ausgewählten Semesters.
        long halbjahr =
            startHalbjahr + (long) semesterNr - 1;

        long jahr = startjahr + halbjahr / 2;

        if (halbjahr % 2 == 0) {
            return "SoSe " + jahr;
        }

        return "WiSe " + jahr + "/"
            + String.format(
                Locale.ROOT,
                "%02d",
                (jahr + 1) % 100
            );
    }

    // Ermittelt das aktuelle persönliche Semester anhand des Studienbeginns.
    public static int aktuellesSemester(String studienjahrgang, LocalDate stichtag) {
        if (studienjahrgang == null || stichtag == null) {
            throw new IllegalArgumentException(
                "Studienbeginn oder Stichtag ungültig."
            );
        }

        Matcher beginn = STUDIENBEGINN.matcher(studienjahrgang.trim());

        if (!beginn.matches()) {
            throw new IllegalArgumentException(
                "Ungültiger Studienjahrgang."
            );
        }

        int startjahr = Integer.parseInt(beginn.group(2));

        // Sommersemester = 0, Wintersemester = 1.
        int startHalbjahr = beginn.group(1).equalsIgnoreCase("WiSe") ? 1 : 0;

        int start = startjahr * 2 + startHalbjahr;

        int jahr = stichtag.getYear();
        int monat = stichtag.getMonthValue();

        int aktuell;

        // Januar bis März gehören zum Wintersemester des Vorjahres.
        if (monat < 4) {
            aktuell = (jahr - 1) * 2 + 1;
        } else if (monat < 10) {
            aktuell = jahr * 2;
        } else {
            aktuell = jahr * 2 + 1;
        }

        // Bei zukünftigen Studienbeginnen frühestens ab Semester 1 planen.
        return Math.max(1, aktuell - start + 1);
    }
}