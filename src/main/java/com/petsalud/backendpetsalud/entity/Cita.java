package com.petsalud.backendpetsalud.entity;

import jakarta.persistence.*;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Entidad JPA de una cita veterinaria (tabla "citas"): une a una mascota con un veterinario en una fecha y hora.
 */
@Schema(description = "Cita veterinaria agendada para una mascota")
@Relation(itemRelation = "cita", collectionRelation = "citas") // nombres en las respuestas HAL
@Entity
@Table(name = "citas")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Cita {

    // Clave primaria autogenerada por la base de datos (AUTO_INCREMENT en MySQL).
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(description = "Identificador de la cita", example = "10", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    // Fecha y hora programadas.
    @Schema(description = "Fecha y hora de la cita (ISO 8601)", example = "2026-12-15T10:30:00")
    private LocalDateTime fechaHora;

    @Schema(description = "Estado de la cita", example = "Agendada", allowableValues = {"Agendada", "Completada", "Cancelada"})
    private String estado; // Ejemplos: "Agendada", "Cancelada", "Completada"

    @Schema(description = "Motivo de la consulta", example = "Vacuna antirrábica")
    private String motivo;

    // Relaciones
    // Mascota que será atendida.
    @ManyToOne
    @JoinColumn(name = "mascota_id")
    @Schema(description = "Mascota atendida; se asigna con el parámetro mascotaId", accessMode = Schema.AccessMode.READ_ONLY)
    private Mascota mascota;

    // Veterinario (usuario con rol VETERINARIO) que realizará la atención.
    @ManyToOne
    @JoinColumn(name = "veterinario_id")
    @Schema(description = "Veterinario a cargo; se asigna con el parámetro veterinarioId", accessMode = Schema.AccessMode.READ_ONLY)
    private Usuario veterinario;
}
