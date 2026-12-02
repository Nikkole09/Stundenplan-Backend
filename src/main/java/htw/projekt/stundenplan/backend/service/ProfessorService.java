package htw.projekt.stundenplan.backend.service;

import htw.projekt.stundenplan.backend.dto.ProfessorCreateRequest;
import htw.projekt.stundenplan.backend.dto.ProfessorCreateResponse;

/**
 * Funktion:
 * Definiert die Funktionen zur administrativen
 * Erstellung neuer Professorenkonten.
 *
 * @author Nicole Eisner
 */

public interface ProfessorService {

    /**
     * Erstellt ein neues Professorenkonto.
     *
     * @param request Name und E-Mail-Adresse des Professors
     * @return ID und Initialpasswort des neu erstellten Professorenkontos
     */

    ProfessorCreateResponse createProfessor(ProfessorCreateRequest request);
}