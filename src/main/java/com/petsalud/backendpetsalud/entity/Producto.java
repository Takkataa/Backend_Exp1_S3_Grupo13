package com.petsalud.backendpetsalud.entity;

import jakarta.persistence.*;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Entidad JPA de un producto o medicamento del inventario (tabla "productos").
 */
@Schema(description = "Producto del catálogo de la clínica")
@Relation(itemRelation = "producto", collectionRelation = "productos") // nombres en las respuestas HAL
@Entity
@Table(name = "productos")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Producto {

    // Clave primaria autogenerada por la base de datos (AUTO_INCREMENT en MySQL).
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(description = "Identificador del producto", example = "3", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @Schema(description = "Nombre del producto", example = "Alimento Premium Adulto 15 kg")
    private String nombre;

    @Schema(description = "Descripción", example = "Alimento seco para perros adultos")
    private String descripcion;

    // BigDecimal evita errores de redondeo propios de double/float al manejar dinero.
    @Schema(description = "Precio en pesos chilenos", example = "15990")
    private BigDecimal precio;

    // Unidades disponibles; se descuenta al realizar una venta.
    @Schema(description = "Unidades disponibles", example = "20")
    private Integer stock;

    // Categoría (alimentos, accesorios, medicamentos, etc.).
    @Schema(description = "Categoría", example = "Alimentos", allowableValues = {"Medicamentos", "Accesorios", "Alimentos"})
    private String categoria;
}

