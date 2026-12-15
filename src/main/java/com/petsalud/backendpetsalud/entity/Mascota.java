package com.petsalud.backendpetsalud.entity;

import jakarta.persistence.*;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

/**
 * Entidad JPA de una mascota (tabla "mascotas"). Pertenece a un usuario (propietario)
 * y tiene un historial de citas y expedientes médicos.
 */
@Schema(description = "Mascota registrada en la clínica")
@Relation(itemRelation = "mascota", collectionRelation = "mascotas") // nombres en las respuestas HAL
@Entity
@Table(name = "mascotas")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Mascota {

    // Clave primaria autogenerada por la base de datos (AUTO_INCREMENT en MySQL).
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(description = "Identificador de la mascota", example = "1", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    // Datos descriptivos de la mascota.
    @Schema(description = "Nombre de la mascota", example = "Firulais")
    private String nombre;

    @Schema(description = "Especie", example = "Perro")
    private String especie;

    @Schema(description = "Raza", example = "Quiltro")
    private String raza;

    @Schema(description = "Fecha de nacimiento (AAAA-MM-DD)", example = "2021-03-15")
    private LocalDate fechaNacimiento;

    @Schema(description = "Sexo: M o H", example = "M")
    private String sexo;

    // Relaciones
    // Dueño de la mascota (N a 1). Se usa para verificar que un cliente solo accede a sus propias mascotas.
    @ManyToOne
    @JoinColumn(name = "usuario_id")
    @Schema(description = "Dueño de la mascota; se asigna con el propietarioId de la ruta", accessMode = Schema.AccessMode.READ_ONLY)
    private Usuario propietario;

    // Citas veterinarias de la mascota.
    @JsonIgnore // relación inversa: se navega con los enlaces HATEOAS y evita JSON recursivo
    @OneToMany(mappedBy = "mascota", cascade = CascadeType.ALL)
    private List<Cita> citas;

    // Historial médico digitalizado (vacunas, diagnósticos y tratamientos).
    @JsonIgnore // relación inversa: se navega con los enlaces HATEOAS y evita JSON recursivo
    @OneToMany(mappedBy = "mascota", cascade = CascadeType.ALL)
    private List<ExpedienteMedico> expedientesMedicos;
}
