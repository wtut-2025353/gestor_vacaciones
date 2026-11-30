package com.GHCorp.gestor_vacaciones.web.exception;

import com.GHCorp.gestor_vacaciones.web.api.ImportacionApiController;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Respuestas de error uniformes para la API REST ({@code /api/**}):
 * {@code { "ok": false, "error": "..." }}.
 */
@RestControllerAdvice(assignableTypes = ImportacionApiController.class)
@Slf4j
public class ApiExceptionHandler {

    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
    public ResponseEntity<Map<String, Object>> handleValidation(BindException ex) {
        String error = ex.getBindingResult().getFieldErrors().stream()
                .map(ApiExceptionHandler::descripcionCampo)
                .collect(Collectors.joining(" "));
        if (error.isBlank()) {
            error = "Los datos enviados no son válidos.";
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("ok", false);
        body.put("error", error);
        body.put("fields", ex.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(FieldError::getField,
                        fieldError -> fieldError.getDefaultMessage() == null
                                ? "inválido" : fieldError.getDefaultMessage(),
                        (a, b) -> a, LinkedHashMap::new)));
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> handleNotReadable(HttpMessageNotReadableException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("ok", false, "error",
                        "El cuerpo de la petición no es un JSON válido o no coincide con el formato esperado."));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalArgument(IllegalArgumentException ex,
                                                                     HttpServletRequest request) {
        log.warn("Petición API rechazada {} {}: {}",
                request.getMethod(), request.getRequestURI(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("ok", false, "error",
                        ex.getMessage() == null ? "Solicitud inválida." : ex.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("Error en API {} {}", request.getMethod(), request.getRequestURI(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("ok", false, "error",
                        "No se pudo completar la operación. Inténtalo de nuevo o contacta al administrador."));
    }

    private static String descripcionCampo(FieldError error) {
        String detalle = error.getDefaultMessage();
        return detalle == null || detalle.isBlank() ? "Campo inválido." : detalle;
    }
}
