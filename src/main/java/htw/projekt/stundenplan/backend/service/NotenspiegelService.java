package htw.projekt.stundenplan.backend.service;

import htw.projekt.stundenplan.backend.dto.notenspiegel.NotenspiegelBestaetigen;
import htw.projekt.stundenplan.backend.dto.notenspiegel.NotenspiegelVorschau;
import htw.projekt.stundenplan.backend.entity.Benutzerkonto;
import htw.projekt.stundenplan.backend.entity.Fortschritt;
import htw.projekt.stundenplan.backend.entity.FortschrittId;
import htw.projekt.stundenplan.backend.entity.Modul;
import htw.projekt.stundenplan.backend.enums.FortschrittStatus;
import htw.projekt.stundenplan.backend.enums.NotenspiegelStatus;
import htw.projekt.stundenplan.backend.repository.BenutzerkontoRepository;
import htw.projekt.stundenplan.backend.repository.FortschrittRepository;
import htw.projekt.stundenplan.backend.repository.ModulRepository;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Liest die Notenspiegel-PDF aus und baut die Vorschau für den Import.
 * Vergleicht jede Leistung aus der PDF mit der Datenbank und speichert nach dem Bestätigen nur die angehakten Leistungen.
 *
 * @author: Maeva Nguemezi
 */
@Service
public class NotenspiegelService {

    private final ModulRepository modulRepository;
    private final FortschrittRepository fortschrittRepository;
    private final BenutzerkontoRepository benutzerkontoRepository;

    /**
     * Erstellt den Service mit den Repositories, die er braucht.
     */
    public NotenspiegelService(ModulRepository modulRepository,
                               FortschrittRepository fortschrittRepository,
                               BenutzerkontoRepository benutzerkontoRepository) {
        this.modulRepository = modulRepository;
        this.fortschrittRepository = fortschrittRepository;
        this.benutzerkontoRepository = benutzerkontoRepository;
    }

    /**
     * Liest die echte HTW-PDF aus und baut die Vorschau.
     * Die PDF hat pro Leistung einen Block, z.B.:
     * Programmierung 1 / SS25 - 02 / 1,7 * / BE / 2 / 6 / PF
     * AN = nur angemeldet, wird ignoriert. Nur BE, NB und EN werden importiert.
     * Wenn ein Modul mehrmals vorkommt, zählt nur der letzte Versuch.
     */
    public List<NotenspiegelVorschau> leseVorschau(MultipartFile datei, Long benutzerId) throws IOException {
        String text = leseTextAusPdf(datei);

        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Keine Leistungen gefunden");
        }

        Optional<Benutzerkonto> benutzerOpt = benutzerkontoRepository.findById(benutzerId);
        if (benutzerOpt.isEmpty() || benutzerOpt.get().getStudienordnung() == null) {
            throw new IllegalArgumentException("Keine Leistungen gefunden");
        }
        Long studienordnungId = benutzerOpt.get().getStudienordnung().getId();

        // NUR deine Studienordnung! In Studienordnung 2 ist B22 = Rechnernetze, in 1 wäre B22 = Mathematik 2.
        // Wenn wir in allen suchen, wird B22 doppelt gefunden und das wird falsch.
        List<Modul> alleModule = modulRepository.findByStudienordnungId(studienordnungId);

        Map<String, NotenspiegelVorschau> nachName = new LinkedHashMap<>();

        java.util.regex.Pattern semesterPattern = java.util.regex.Pattern.compile("(WS\\d{2}(/\\d{2})?|SS\\d{2})\\s*-\\s*\\d{2}");
        java.util.regex.Pattern statusPattern = java.util.regex.Pattern.compile("(BE|NB|AN|EN)\\s*/\\s*\\d+");
        java.util.regex.Pattern notePattern = java.util.regex.Pattern.compile("([1-5],[0-9])(\\s*\\*)?|mE|oE");

        String[] zeilen = text.split("\\r?\\n");
        String aktuellerName = null;

        for (int i = 0; i < zeilen.length; i++) {
            String zeile = zeilen[i].trim();
            if (zeile.isEmpty()) {
                continue;
            }

            java.util.regex.Matcher semesterMatcher = semesterPattern.matcher(zeile);

            if (semesterMatcher.find()) {
                String vorSemester = zeile.substring(0, semesterMatcher.start()).trim();
                if (!vorSemester.isEmpty()
                        && !vorSemester.startsWith("HTW")
                        && !vorSemester.startsWith("Bescheinigung")) {
                    aktuellerName = vorSemester;
                }
                if (aktuellerName == null) {
                    continue;
                }

                aktuellerName = aktuellerName.trim();

                String nachSemester = zeile.substring(semesterMatcher.end()).trim();

                String restText = nachSemester;
                int j = i;
                while (restText.isEmpty() && j + 1 < zeilen.length && j < i + 3) {
                    j++;
                    restText = zeilen[j].trim();
                    if (restText.equals("Keine") || restText.equals("Prüfungs-") || restText.equals("teilnahme")) {
                        restText = "";
                    }
                }
                if (j > i) {
                    i = j;
                }

                String note = "";
                java.util.regex.Matcher noteMatcher = notePattern.matcher(restText);
                if (noteMatcher.find()) {
                    note = noteMatcher.group(1);
                    if (note == null) {
                        note = noteMatcher.group(0);
                    }
                    note = note.replace("*", "").trim();
                }

                String statusKuerzel = "";
                java.util.regex.Matcher statusMatcher = statusPattern.matcher(restText);
                if (statusMatcher.find()) {
                    statusKuerzel = statusMatcher.group(1);
                } else {
                    if (i + 1 < zeilen.length) {
                        java.util.regex.Matcher m2 = statusPattern.matcher(zeilen[i + 1].trim());
                        if (m2.find()) {
                            statusKuerzel = m2.group(1);
                            i++;
                        }
                    }
                }

                if (statusKuerzel.equals("AN") || statusKuerzel.isEmpty()) {
                    aktuellerName = null;
                    continue;
                }

                String ergebnis = switch (statusKuerzel) {
                    case "BE" -> "bestanden";
                    case "NB", "EN" -> "nicht bestanden";
                    default -> "";
                };

                String gesuchterName = normalisiereModulname(aktuellerName);
                Optional<Modul> modulOpt = alleModule.stream()
                        .filter(m -> normalisiereModulname(m.getName()).equals(gesuchterName))
                        .findFirst();
                String nummer = modulOpt.map(Modul::getNummer).orElse("");

                NotenspiegelStatus status = bestimmeVorschauStatus(nummer, note, ergebnis, benutzerId);

                NotenspiegelVorschau eintrag = new NotenspiegelVorschau();
                eintrag.setModulnummer(nummer);
                eintrag.setModulname(aktuellerName);
                eintrag.setNote(note);
                eintrag.setErgebnis(ergebnis);
                eintrag.setStatus(status);
                eintrag.setAusgewaehlt(status == NotenspiegelStatus.NEU);
                eintrag.setGrund(baueGrund(status));

                nachName.put(aktuellerName, eintrag);
                aktuellerName = null;
                continue;
            }

            if (zeile.startsWith("HTW Berlin")
                    || zeile.startsWith("Bescheinigung")
                    || zeile.startsWith("In nachfolgend")
                    || zeile.startsWith("Informatik und Wirtschaft")
                    || zeile.startsWith("Fremdsprache")
                    || zeile.startsWith("Summe aller")
                    || zeile.startsWith("Diese Bescheinigung")
                    || zeile.startsWith("Die Angaben")
                    || zeile.startsWith("Verifikations")
                    || zeile.startsWith("Mögliche Leistungsbeurteilungen")
                    || zeile.startsWith("Prüfungsstatus")
                    || zeile.startsWith("LP=")
                    || zeile.equals("PF") || zeile.equals("WP")
                    || zeile.matches("\\d+")
                    || zeile.contains("Matrikelnummer")
                    || zeile.contains("Nachname")
                    || zeile.contains("Vorname")
                    || zeile.contains("Geboren")
                    || zeile.contains("Immatrikulation")
                    || zeile.contains("Druckdatum")
                    || zeile.contains("Seite")
                    || zeile.contains("Frau")
                    || zeile.contains("Studierendenservice")
                    || zeile.contains("Treskowallee")
                    || zeile.contains("Telefon")
                    || zeile.contains("Kontaktformular")
                    || zeile.contains("www.htw-berlin")) {
                continue;
            }

            aktuellerName = zeile.trim();
        }

        List<NotenspiegelVorschau> vorschau = new ArrayList<>(nachName.values());

        if (vorschau.isEmpty()) {
            throw new IllegalArgumentException("Keine Leistungen gefunden");
        }

        return vorschau;
    }

    /**
     * Bestimmt den Vorschau-Status für eine Leistung aus der PDF.
     * NICHT_ZUGEORDNET = Modul gibt es in der Studienordnung nicht.
     * NEU = Modul gibt es, aber noch nicht im Fortschritt.
     * VORHANDEN = Note + Status schon genau so gespeichert.
     * KONFLIKT = schon gespeichert, aber Note oder Status sind anders.
     */
    public NotenspiegelStatus bestimmeVorschauStatus(String modulNummer, String note, String ergebnis, Long benutzerId) {
        if (modulNummer == null || modulNummer.isBlank()) {
            return NotenspiegelStatus.NICHT_ZUGEORDNET;
        }

        Optional<Benutzerkonto> benutzerOpt = benutzerkontoRepository.findById(benutzerId);
        if (benutzerOpt.isEmpty() || benutzerOpt.get().getStudienordnung() == null) {
            return NotenspiegelStatus.NICHT_ZUGEORDNET;
        }
        Long studienordnungId = benutzerOpt.get().getStudienordnung().getId();

        // NUR in deiner Studienordnung suchen, sonst wird B22 doppelt gefunden
        Optional<Modul> modulOpt = modulRepository.findByStudienordnungIdAndNummer(studienordnungId, modulNummer);
        if (modulOpt.isEmpty()) {
            return NotenspiegelStatus.NICHT_ZUGEORDNET;
        }

        Modul modul = modulOpt.get();

        Optional<Fortschritt> fortschrittOpt =
                fortschrittRepository.findById(new FortschrittId(benutzerId, modul.getId()));
        if (fortschrittOpt.isEmpty()) {
            return NotenspiegelStatus.NEU;
        }

        Fortschritt fortschritt = fortschrittOpt.get();

        String gespeicherteNote = fortschritt.getNote() == null ? "" : fortschritt.getNote().toPlainString();
        String pdfNoteNormalisiert = note.replace(",", ".");
        String gespeicherteNoteNormalisiert = gespeicherteNote.replace(",", ".");

        String gespeicherterStatus = normalisiereStatus(fortschritt.getStatus() == null ? "" : fortschritt.getStatus().name());
        String pdfStatusNormalisiert = normalisiereStatus(ergebnis);

        if (gespeicherteNoteNormalisiert.equals(pdfNoteNormalisiert)
                && gespeicherterStatus.equals(pdfStatusNormalisiert)) {
            return NotenspiegelStatus.VORHANDEN;
        }

        return NotenspiegelStatus.KONFLIKT;
    }

    /**
     * Speichert nur die Leistungen, die der User in der Vorschau angehakt hat.
     * VORHANDEN und NICHT_ZUGEORDNET werden nie gespeichert.
     * KONFLIKT wird nur gespeichert, wenn konflikteUeberschreiben = true ist.
     */
    public int bestaetige(NotenspiegelBestaetigen bestaetigen, Long benutzerId) {
        int gespeichert = 0;

        if (bestaetigen == null || bestaetigen.getEintraege() == null) {
            return 0;
        }

        Optional<Benutzerkonto> benutzerOpt = benutzerkontoRepository.findById(benutzerId);
        if (benutzerOpt.isEmpty()) {
            return 0;
        }
        Benutzerkonto benutzer = benutzerOpt.get();
        Long studienordnungId = benutzer.getStudienordnung() == null ? null : benutzer.getStudienordnung().getId();
        if (studienordnungId == null) {
            return 0;
        }

        for (NotenspiegelVorschau eintrag : bestaetigen.getEintraege()) {
            if (!eintrag.isAusgewaehlt()) {
                continue;
            }

            NotenspiegelStatus status = bestimmeVorschauStatus(
                    eintrag.getModulnummer(), eintrag.getNote(), eintrag.getErgebnis(), benutzerId);
            if (status == NotenspiegelStatus.VORHANDEN || status == NotenspiegelStatus.NICHT_ZUGEORDNET) {
                continue;
            }

            if (status == NotenspiegelStatus.KONFLIKT && !bestaetigen.isKonflikteUeberschreiben()) {
                continue;
            }

            Optional<Modul> modulOpt = modulRepository.findByStudienordnungIdAndNummer(studienordnungId, eintrag.getModulnummer());
            if (modulOpt.isEmpty()) {
                continue;
            }
            Modul modul = modulOpt.get();

            Fortschritt fortschritt = fortschrittRepository
                    .findById(new FortschrittId(benutzerId, modul.getId()))
                    .orElse(new Fortschritt(benutzer, modul));

            FortschrittStatus neuerStatus = parseStatus(eintrag.getErgebnis());
            fortschritt.setStatus(neuerStatus);
            fortschritt.setNote(neuerStatus == FortschrittStatus.BESTANDEN ? parseNote(eintrag.getNote()) : null);

            fortschrittRepository.save(fortschritt);
            gespeichert++;
        }

        return gespeichert;
    }

    /**
     * Baut den Grund-Text für die Vorschau, damit der User weiß, warum dieser Status da steht.
     */
    private String baueGrund(NotenspiegelStatus status) {
        return switch (status) {
            case NEU -> "Noch nicht gespeichert, wird importiert.";
            case VORHANDEN -> "Schon genau so gespeichert, wird nicht nochmal gespeichert.";
            case KONFLIKT -> "Schon gespeichert, aber mit anderer Note oder anderem Status.";
            case NICHT_ZUGEORDNET -> "Modul gibt es nicht in deiner Studienordnung, wird nicht gespeichert.";
        };
    }

    /**
     * Macht einen Modulnamen vergleichbar.
     * Alles klein, alle Leerzeichen, auch die unsichtbaren aus der PDF, und /, :, - und . weg.
     */
    private String normalisiereModulname(String name) {
        if (name == null) {
            return "";
        }
        return name.toLowerCase()
                .replace("\u00A0", "")
                .replace("\u2007", "")
                .replace("\u202F", "")
                .replace(" ", "")
                .replace("/", "")
                .replace(":", "")
                .replace("-", "")
                .replace(".", "")
                .replace("(", "")
                .replace(")", "")
                .replace(",", "")
                .trim();
    }

    /**
     * Bringt einen Status auf eine Form zum Vergleichen.
     * NICHT_BESTANDEN, "nicht bestanden" und "durchgefallen" werden alle zu "nichtbestanden".
     */
    private String normalisiereStatus(String status) {
        if (status == null) {
            return "";
        }
        String normalisiert = status.trim().toLowerCase().replace("_", "").replace(" ", "");
        if (normalisiert.equals("durchgefallen")) {
            return "nichtbestanden";
        }
        return normalisiert;
    }

    /**
     * Wandelt die Note aus der PDF in eine Zahl für die DB um.
     */
    private BigDecimal parseNote(String noteAusPdf) {
        if (noteAusPdf == null || noteAusPdf.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(noteAusPdf.trim().replace(",", "."));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Wandelt den Status aus der PDF in das Enum für die DB um.
     */
    private FortschrittStatus parseStatus(String statusAusPdf) {
        if (statusAusPdf == null) {
            return FortschrittStatus.OFFEN;
        }
        String normalisiert = statusAusPdf.trim().toLowerCase();
        if (normalisiert.equals("bestanden")) {
            return FortschrittStatus.BESTANDEN;
        }
        if (normalisiert.equals("nicht bestanden") || normalisiert.equals("durchgefallen")) {
            return FortschrittStatus.NICHT_BESTANDEN;
        }
        if (normalisiert.equals("belegt")) {
            return FortschrittStatus.BELEGT;
        }
        return FortschrittStatus.OFFEN;
    }

    /**
     * Holt den reinen Text aus der PDF-Datei mit PDFBox.
     */
    private String leseTextAusPdf(MultipartFile datei) throws IOException {
        try (PDDocument dokument = Loader.loadPDF(datei.getBytes())) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(dokument);
        } catch (IOException e) {
            throw new IOException("PDF konnte nicht gelesen werden", e);
        }
    }
}