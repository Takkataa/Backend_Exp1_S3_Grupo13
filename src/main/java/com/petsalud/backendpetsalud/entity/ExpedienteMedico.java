package com.petsalud.backendpetsalud.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Entidad JPA de un registro del historial clínico de una mascota (tabla "expedientes_medicos").
 * Contiene datos sensibles, por eso solo VETERINARIO/ADMIN pueden crearlos y el cliente únicamente
 * puede ver los de sus propias mascotas.
 *
 * Un registro clínico incompleto no sirve: descripción, diagnóstico y tratamiento son obligatorios
 * (Bean Validation). La API rechaza el registro con 400 y además Hibernate lo vuelve a validar al guardarlo.
 */
@Schema(description = "Registro del expediente médico de una mascota")
@Relation(itemRelation = "expediente", collectionRelation = "expedientes") // nombres en las respuestas HAL
@Entity
@Table(name = "expedientes_medicos")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExpedienteMedico {

    // Clave primaria autogenerada por la base de datos (AUTO_INCREMENT en MySQL).
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(description = "Identificador del registro clínico", example = "5", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    // Fecha del registro (se asigna automáticamente al guardarlo).
    @Schema(description = "Fecha del registro; la asigna el servidor", example = "2026-12-15T11:00:00", accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime fecha;

    @Schema(description = "Descripción de la consulta", requiredMode = Schema.RequiredMode.REQUIRED, example = "Control anual y vacunación")
    @NotBlank(message = "La descripción es obligatoria")
    @Size(max = 255, message = "Máximo 255 caracteres")
    private String descripcion;

    // Diagnóstico y tratamiento indicados por el veterinario.
    @Schema(description = "Diagnóstico", requiredMode = Schema.RequiredMode.REQUIRED, example = "Otitis externa leve")
    @NotBlank(message = "El diagnóstico es obligatorio")
    @Size(max = 255, message = "Máximo 255 caracteres")
    private String diagnostico;

    @Schema(description = "Tratamiento indicado", requiredMode = Schema.RequiredMode.REQUIRED, example = "Gotas óticas cada 12 horas por 7 días")
    @NotBlank(message = "El tratamiento es obligatorio")
    @Size(max = 255, message = "Máximo 255 caracteres")
    private String tratamiento;

    // Relaciones
    // Mascota a la que pertenece el registro.
    @ManyToOne
    @JoinColumn(name = "mascota_id")
    @Schema(description = "Mascota del registro; se asigna con el parámetro mascotaId", accessMode = Schema.AccessMode.READ_ONLY)
    private Mascota mascota;

    // Veterinario que lo redactó.
    @ManyToOne
    @JoinColumn(name = "veterinario_id")
    @Schema(description = "Veterinario que registra; se asigna con el parámetro veterinarioId", accessMode = Schema.AccessMode.READ_ONLY)
    private Usuario veterinario;
}
