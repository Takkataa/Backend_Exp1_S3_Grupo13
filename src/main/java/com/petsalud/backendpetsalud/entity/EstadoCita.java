package com.petsalud.backendpetsalud.entity;

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Estados posibles de una cita y las transiciones permitidas entre ellos.
 *
 * Agendada ──► Completada
 *     └──────► Cancelada
 *
 * Completada y Cancelada son estados finales: una cita atendida no se puede cancelar,
 * y una cita cancelada no se puede volver a completar.
 *
 * En la base de datos el estado se sigue guardando como texto ("Agendada", "Completada", "Cancelada"),
 * así no hace falta migrar los datos existentes. El enum solo centraliza las reglas.
 */
public enum EstadoCita {

    AGENDADA("Agendada"),
    COMPLETADA("Completada"),
    CANCELADA("Cancelada");

    private final String valor;

    EstadoCita(String valor) {
        this.valor = valor;
    }

    /** Texto que se guarda en la base de datos y se muestra en la API. */
    public String getValor() {
        return valor;
    }

    /** Completada y Cancelada no admiten más cambios. */
    public boolean esFinal() {
        return this != AGENDADA;
    }

    /** Solo una cita Agendada puede pasar a Completada o Cancelada. */
    public boolean puedeCambiarA(EstadoCita destino) {
        return this == AGENDADA && destino != AGENDADA;
    }

    /**
     * Convierte el texto recibido (sin distinguir mayúsculas) en un estado.
     *
     * @throws IllegalArgumentException si no es un estado válido (la API responde 400)
     */
    public static EstadoCita desde(String texto) {
        return Arrays.stream(values())
                .filter(estado -> estado.valor.equalsIgnoreCase(texto == null ? "" : texto.trim()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Estado inválido: '" + texto + "'. Valores permitidos: " + valoresPermitidos()));
    }

    /** "Agendada, Completada, Cancelada" (para los mensajes de error). */
    public static String valoresPermitidos() {
        return Arrays.stream(values()).map(EstadoCita::getValor).collect(Collectors.joining(", "));
    }
}
