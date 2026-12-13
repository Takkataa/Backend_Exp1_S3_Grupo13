package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.service.ConflictoException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.TreeMap;

/**
 * Traduce los errores de negocio a respuestas HTTP coherentes con el contrato OpenAPI.
 *
 * Antes, una IllegalArgumentException del servicio (email repetido, mascota inexistente, producto sin stock)
 * llegaba al cliente como 500 "error interno". Ahora responde 400 con un cuerpo estándar RFC 7807
 * (application/problem+json): {"type", "title", "status", "detail", "instance"}.
 *
 * Además:
 * - ConflictoException (horario ocupado, cambio de estado no permitido) responde 409 Conflict.
 * - Los datos incompletos (Bean Validation, por ejemplo un expediente sin diagnóstico) responden 400
 *   con la lista de campos que fallaron en "errores".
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

    /** La solicitud choca con el estado actual de los datos (409). */
    @ExceptionHandler(ConflictoException.class)
    public ProblemDetail conflicto(ConflictoException ex, HttpServletRequest request) {
        return problema(HttpStatus.CONFLICT, "Conflicto", ex.getMessage(), request);
    }

    /** Cuerpo JSON con campos obligatorios vacíos o inválidos (@Valid en el controlador). */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail datosIncompletos(MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> errores = new TreeMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            errores.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        ProblemDetail problema = problema("Datos incompletos",
                "Revise los campos obligatorios: " + String.join(", ", errores.keySet()), request);
        problema.setProperty("errores", errores);
        return problema;
    }

    /** Misma validación, cuando se detecta al guardar en la base de datos (por ejemplo, desde otro servicio). */
    @ExceptionHandler(ConstraintViolationException.class)
    public ProblemDetail datosIncompletosAlGuardar(ConstraintViolationException ex, HttpServletRequest request) {
        Map<String, String> errores = new TreeMap<>();
        ex.getConstraintViolations().forEach(v -> errores.putIfAbsent(v.getPropertyPath().toString(), v.getMessage()));
        ProblemDetail problema = problema("Datos incompletos",
                "Revise los campos obligatorios: " + String.join(", ", errores.keySet()), request);
        problema.setProperty("errores", errores);
        return problema;
    }

    private static ProblemDetail problema(String titulo, String detalle, HttpServletRequest request) {
        return problema(HttpStatus.BAD_REQUEST, titulo, detalle, request);
    }

    private static ProblemDetail problema(HttpStatus estado, String titulo, String detalle, HttpServletRequest request) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(estado, detalle);
        problema.setTitle(titulo);
        problema.setInstance(URI.create(request.getRequestURI()));
        return problema;
    }
}
