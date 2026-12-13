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
 * Entidad JPA del programa de fidelización: puntos otorgados a un usuario por compras o servicios (tabla "recompensas").
 */
@Schema(description = "Puntos de fidelización de un cliente")
@Relation(itemRelation = "recompensa", collectionRelation = "recompensas") // nombres en las respuestas HAL
@Entity
@Table(name = "recompensas")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Recompensa {

    // Clave primaria autogenerada por la base de datos (AUTO_INCREMENT en MySQL).
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(description = "Identificador de la recompensa", example = "2", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    // Puntos otorgados.
    @Schema(description = "Puntos otorgados", example = "150")
    private Integer puntos;

    @Schema(description = "Motivo de los puntos", example = "Compra superior a $15.000")
    private String descripcion;

    @Schema(description = "Fecha de la recompensa; la asigna el servidor", example = "2026-12-15T12:50:00", accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime fecha;

    // Relaciones
    // Usuario que recibe los puntos.
    @ManyToOne
    @JoinColumn(name = "usuario_id")
    @Schema(description = "Cliente que recibe los puntos; se asigna con el usuarioId de la ruta", accessMode = Schema.AccessMode.READ_ONLY)
    private Usuario usuario;
}
