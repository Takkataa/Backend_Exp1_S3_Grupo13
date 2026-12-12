package com.petsalud.backendpetsalud.entity;

import jakarta.persistence.*;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Entidad JPA de una venta (tabla "ventas"): quién compró, qué productos y por cuánto.
 */
@Schema(description = "Venta de productos a un cliente")
@Relation(itemRelation = "venta", collectionRelation = "ventas") // nombres en las respuestas HAL
@Entity
@Table(name = "ventas")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Venta {

    // Clave primaria autogenerada por la base de datos (AUTO_INCREMENT en MySQL).
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(description = "Identificador de la venta", example = "7", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @Schema(description = "Fecha de la venta; la asigna el servidor", example = "2026-12-15T12:45:00", accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime fecha;

    // Suma de los precios de los productos vendidos.
    @Schema(description = "Total calculado por el servidor", example = "20980", accessMode = Schema.AccessMode.READ_ONLY)
    private BigDecimal total;

    // Relaciones
    // Cliente que realizó la compra.
    @ManyToOne
    @JoinColumn(name = "usuario_id")
    @Schema(description = "Cliente que compra; se asigna con el parámetro usuarioId", accessMode = Schema.AccessMode.READ_ONLY)
    private Usuario usuario;

    @ManyToMany
    @JoinTable(
            name = "venta_productos",
            joinColumns = @JoinColumn(name = "venta_id"),
            inverseJoinColumns = @JoinColumn(name = "producto_id")
    )
    // Productos de la venta (N a N). La tabla intermedia "venta_productos" se crea automáticamente.
    @Schema(description = "Productos vendidos", accessMode = Schema.AccessMode.READ_ONLY)
    private List<Producto> productos;
}
