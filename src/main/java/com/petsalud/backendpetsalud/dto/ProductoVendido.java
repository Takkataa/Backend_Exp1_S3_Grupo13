package com.petsalud.backendpetsalud.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;

import java.math.BigDecimal;

/**
 * Fila del reporte de productos más vendidos.
 *
 * @param productoId       id del producto
 * @param nombre           nombre del producto
 * @param categoria        categoría (Medicamentos, Accesorios o Alimentos)
 * @param unidadesVendidas unidades vendidas en el período
 * @param montoTotal       suma de los precios de esas unidades
 */
@Schema(description = "Producto del reporte de más vendidos")
@Relation(itemRelation = "producto", collectionRelation = "productos")
public record ProductoVendido(
        @Schema(description = "Id del producto", example = "2") Long productoId,
        @Schema(description = "Nombre del producto", example = "Alimento Premium Adulto 15 kg") String nombre,
        @Schema(description = "Categoría", example = "Alimentos") String categoria,
        @Schema(description = "Unidades vendidas en el período", example = "12") Long unidadesVendidas,
        @Schema(description = "Monto vendido en el período (pesos)", example = "191880") BigDecimal montoTotal) {
}
