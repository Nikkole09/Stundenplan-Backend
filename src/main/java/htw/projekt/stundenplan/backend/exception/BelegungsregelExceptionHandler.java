package htw.projekt.stundenplan.backend.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class BelegungsregelExceptionHandler {

    // Gibt die konkrete Belegungsfehlermeldung an das Frontend zurück.
    @ExceptionHandler(BelegungsregelException.class)
    public ResponseEntity<Map<String, String>> handleBelegungsfehler(BelegungsregelException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
        .body(Map.of("message", exception.getMessage()));
    }
}