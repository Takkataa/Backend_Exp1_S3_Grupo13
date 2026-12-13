package com.petsalud.backendpetsalud.service;

/**
 * La solicitud es válida, pero choca con el estado actual de los datos.
 * La API la responde con 409 Conflict (ver ManejadorGlobalErrores).
 *
 * Ejemplos: el veterinario ya tiene una cita en ese horario, o se intenta cancelar una cita ya completada.
 */
public class ConflictoException extends RuntimeException {

    public ConflictoException(String mensaje) {
        super(mensaje);
    }
}
