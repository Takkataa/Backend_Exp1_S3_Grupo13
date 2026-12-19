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
 * Entidad JPA de una notificación enviada a un usuario (tabla "notificaciones").
 */
@Schema(description = "Notificación enviada a un usuario")
@Relation(itemRelation = "notificacion", collectionRelation = "notificaciones") // nombres en las respuestas HAL
@Entity
@Table(name = "notificaciones")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Notificacion {

    // Clave primaria autogenerada por la base de datos (AUTO_INCREMENT en MySQL).
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(description = "Identificador de la notificación", example = "4", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @Schema(description = "Texto de la notificación", example = "Recordatorio: control de Firulais el 15/12 a las 10:30")
    private String mensaje;

    @Schema(description = "Tipo", example = "Recordatorio", allowableValues = {"Promoción", "Recordatorio", "Evento"})
    private String tipo; // Ejemplos: "Promoción", "Recordatorio", "Evento"

    @Schema(description = "Fecha de envío; la asigna el servidor", accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime fecha;

    // Indica si el usuario ya la leyó.
    @Schema(description = "Indica si el destinatario ya la leyó", example = "false", accessMode = Schema.AccessMode.READ_ONLY)
    private Boolean leida;

    // Relaciones
    // Usuario destinatario.
    @ManyToOne
    @JoinColumn(name = "usuario_id")
    @Schema(description = "Destinatario; se asigna con el usuarioId de la ruta", accessMode = Schema.AccessMode.READ_ONLY)
    private Usuario usuario;
}
