package com.petsalud.backendpetsalud.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.hateoas.server.core.Relation;

import java.time.LocalDateTime;

/**
 * Entidad JPA de un pedido de reposición a proveedor (tabla "pedidos_proveedor").
 *
 * Se genera automáticamente cuando una venta deja el stock de un producto bajo el umbral configurado
 * (app.inventario.umbral-stock). Queda "Pendiente" hasta que el administrador registra su recepción,
 * momento en que la cantidad pedida se suma al stock.
 */
@Schema(description = "Pedido de reposición a proveedor, generado cuando el stock baja del umbral")
@Relation(itemRelation = "pedido", collectionRelation = "pedidos") // nombres en las respuestas HAL
@Entity
@Table(name = "pedidos_proveedor")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PedidoProveedor {

    public static final String PENDIENTE = "Pendiente";
    public static final String RECIBIDO = "Recibido";

    // Clave primaria autogenerada por la base de datos.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(description = "Identificador del pedido", example = "1", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    // Producto que se debe reponer.
    @ManyToOne
    @JoinColumn(name = "producto_id")
    @Schema(description = "Producto a reponer", accessMode = Schema.AccessMode.READ_ONLY)
    private Producto producto;

    @Schema(description = "Unidades solicitadas al proveedor", example = "20", accessMode = Schema.AccessMode.READ_ONLY)
    private Integer cantidad;

    @Schema(description = "Stock que tenía el producto cuando se generó el pedido", example = "4",
            accessMode = Schema.AccessMode.READ_ONLY)
    private Integer stockAlGenerar;

    @Schema(description = "Fecha en que se generó el pedido", accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime fechaSolicitud;

    @Schema(description = "Fecha en que se recibió la mercadería", accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime fechaRecepcion;

    @Schema(description = "Estado del pedido", example = "Pendiente", allowableValues = {"Pendiente", "Recibido"},
            accessMode = Schema.AccessMode.READ_ONLY)
    private String estado;
}
