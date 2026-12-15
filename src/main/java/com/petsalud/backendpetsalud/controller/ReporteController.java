package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.dto.ProductoVendido;
import com.petsalud.backendpetsalud.repository.VentaRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * Reportes de ventas para la gerencia (/api/reportes).
 */
@Tag(name = "Reportes")
@RestController
@RequestMapping("/api/reportes")
public class ReporteController {

    // Fecha de inicio por defecto: incluye todo el historial.
    private static final LocalDate DESDE_POR_DEFECTO = LocalDate.of(2000, 1, 1);

    @Autowired
    private VentaRepository ventaRepository;

    /**
     * GET /api/reportes/productos-mas-vendidos?desde=2026-12-01&hasta=2026-12-31&top=5
     * Seguridad: ADMIN.
     */
    @Operation(summary = "Productos más vendidos",
            description = "Ranking de productos por unidades vendidas en un período, con el monto vendido. "
                    + "Sin fechas incluye todo el historial. Cada fila enlaza al producto. Rol: ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Ranking de productos (HAL: _embedded.productos)"),
            @ApiResponse(responseCode = "400", description = "Fecha con formato inválido o rango incorrecto",
                    content = @Content),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content)
    })
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/productos-mas-vendidos")
    public ResponseEntity<CollectionModel<EntityModel<ProductoVendido>>> productosMasVendidos(
            @Parameter(description = "Desde (AAAA-MM-DD, opcional)", example = "2026-12-01")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @Parameter(description = "Hasta, inclusive (AAAA-MM-DD, opcional)", example = "2026-12-31")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @Parameter(description = "Cantidad de productos del ranking (1 a 50)", example = "5")
            @RequestParam(defaultValue = "5") int top) {
        LocalDate inicio = desde != null ? desde : DESDE_POR_DEFECTO;
        LocalDate fin = hasta != null ? hasta : LocalDate.now();
        if (fin.isBefore(inicio)) {
            throw new IllegalArgumentException("La fecha hasta no puede ser anterior a la fecha desde");
        }
        if (top < 1 || top > 50) {
            throw new IllegalArgumentException("El parámetro top debe estar entre 1 y 50");
        }
        List<EntityModel<ProductoVendido>> filas = ventaRepository
                .productosMasVendidos(inicio.atStartOfDay(), fin.plusDays(1).atStartOfDay().minusNanos(1),
                        PageRequest.of(0, top))
                .stream()
                .map(fila -> EntityModel.of(fila,
                        linkTo(methodOn(ProductoController.class).obtenerProductoPorId(fila.productoId()))
                                .withRel("producto")))
                .toList();
        return ResponseEntity.ok(CollectionModel.of(filas,
                linkTo(methodOn(ReporteController.class).productosMasVendidos(desde, hasta, top)).withSelfRel(),
                linkTo(methodOn(ProductoController.class).listarProductos()).withRel("productos")));
    }
}
