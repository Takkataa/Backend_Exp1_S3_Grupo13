package com.petsalud.backendpetsalud.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;
import java.time.format.DateTimeParseException;

/**
 * Traduce los errores de negocio a respuestas HTTP coherentes con el contrato OpenAPI.
 *
 * Antes, una IllegalArgumentException del servicio (email repetido, mascota inexistente, producto sin stock)
 * llegaba al cliente como 500 "error interno". Ahora responde 400 con un cuerpo estándar RFC 7807
 * (application/problem+json): {"type", "title", "status", "detail", "instance"}.
 *
 * No captura las excepciones de seguridad: los 401 y 403 los sigue resolviendo Spring Security.
 */
@RestControllerAdvice
public class ManejadorGlobalErrores {

    /** Reglas de negocio no cumplidas o referencias a registros que no existen. */
    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail datosInvalidos(IllegalArgumentException ex, HttpServletRequest request) {
        return problema("Solicitud inválida", ex.getMessage(), request);
    }

    /** Fechas que no siguen el formato ISO 8601 (por ejemplo, en citas). */
    @ExceptionHandler(DateTimeParseException.class)
    public ProblemDetail fechaInvalida(DateTimeParseException ex, HttpServletRequest request) {
        return problema("Fecha inválida",
                "La fecha '" + ex.getParsedString() + "' no tiene el formato ISO 8601 (ej: 2026-12-15T10:30:00)",
                request);
    }

    private static ProblemDetail problema(String titulo, String detalle, HttpServletRequest request) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detalle);
        problema.setTitle(titulo);
        problema.setInstance(URI.create(request.getRequestURI()));
        return problema;
    }
}
