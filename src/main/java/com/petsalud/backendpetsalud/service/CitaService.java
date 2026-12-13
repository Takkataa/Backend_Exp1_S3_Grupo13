package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Cita;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Contrato de la lógica de negocio de citas veterinarias.
 */
public interface CitaService {
    /**
     * Agenda una cita para una mascota con un veterinario. Estado inicial: "Agendada".
     *
     * @throws ConflictoException si el veterinario ya tiene una cita activa a esa hora (409)
     */
    Cita agendarCita(Long mascotaId, Long veterinarioId, LocalDateTime fechaHora, String motivo);
    /**
     * Busca una cita por id.
     */
    Optional<Cita> obtenerCitaPorId(Long id);
    /**
     * Lista todas las citas registradas.
     */
    List<Cita> listarTodasLasCitas();
    /**
     * Cambia el estado de una cita. Solo se permite Agendada -> Completada o Agendada -> Cancelada.
     *
     * @throws IllegalArgumentException si la cita no existe o el estado no es válido (400)
     * @throws ConflictoException si la cita ya está Completada o Cancelada (409)
     */
    Cita actualizarEstadoCita(Long id, String nuevoEstado);
    /**
     * Cancela una cita: la conserva con estado "Cancelada" (no la borra) y libera el horario.
     *
     * @throws IllegalArgumentException si la cita no existe (400)
     * @throws ConflictoException si la cita ya está Completada o Cancelada (409)
     */
    Cita cancelarCita(Long id);
    /**
     * Citas de una mascota.
     */
    List<Cita> listarCitasPorMascota(Long mascotaId);
    /**
     * Citas de un veterinario.
     */
    List<Cita> listarCitasPorVeterinario(Long veterinarioId);
    /**
     * Citas dentro de un rango de fechas.
     */
    List<Cita> listarCitasEntreFechas(LocalDateTime inicio, LocalDateTime fin);
}
