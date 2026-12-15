package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Venta;
import com.petsalud.backendpetsalud.hateoas.VentaModelAssembler;
import com.petsalud.backendpetsalud.service.VentaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.IanaLinkRelations;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * Endpoints REST de ventas (/api/ventas).
 * Cada venta incluye enlaces HATEOAS al cliente, a sus compras y recompensas, y a cada producto vendido
 * (ver VentaModelAssembler).
 */
@Tag(name = "Ventas")
@RestController
@RequestMapping("/api/ventas")
public class VentaController {

    // Servicio con la lógica de negocio.
    @Autowired
    private VentaService ventaService;

    // Agrega los enlaces HATEOAS a cada venta.
    @Autowired
    private VentaModelAssembler assembler;

    /**
     * POST /api/ventas?usuarioId=...
     * El cuerpo es la lista de ids de productos a comprar; cada id equivale a una unidad.
     * Seguridad: VETERINARIO/ADMIN, o el propio cliente comprando para sí mismo.
     */
    @Operation(summary = "Registrar una venta",
            description = "Registra la compra de los productos indicados (lista de ids). Cada id equivale a una unidad: "
                    + "[3, 3] compra dos unidades del producto 3. Descuenta el stock y calcula el total. Roles: VETERINARIO, ADMIN o el propio CLIENTE (solo a su nombre).")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Venta registrada"),
            @ApiResponse(responseCode = "400", description = "El cliente o algún producto no existe, la lista está vacía o no hay stock suficiente",
                    content = @Content),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "Intenta comprar a nombre de otra persona", content = @Content)
    })
    @PreAuthorize("hasAnyRole('VETERINARIO','ADMIN') or @authz.esUsuario(#usuarioId)")
    @PostMapping
    public ResponseEntity<EntityModel<Venta>> realizarVenta(
            @Parameter(description = "Id del cliente que compra", example = "3") @RequestParam Long usuarioId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Ids de los productos comprados (un id por unidad)",
                    content = @Content(examples = {
                            @ExampleObject(name = "Dos productos", value = "[1, 2]"),
                            @ExampleObject(name = "Dos unidades del mismo producto", value = "[3, 3]")}))
            @RequestBody List<Long> productosIds) {
        Venta nuevaVenta = ventaService.realizarVenta(usuarioId, productosIds);
        EntityModel<Venta> model = assembler.toModel(nuevaVenta);
        return ResponseEntity.created(model.getRequiredLink(IanaLinkRelations.SELF).toUri()).body(model);
    }

    /**
     * GET /api/ventas/{id}
     * Seguridad: VETERINARIO/ADMIN.
     */
    @Operation(summary = "Obtener una venta",
            description = "Devuelve la venta con enlaces al cliente y a cada producto vendido. Roles: VETERINARIO o ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Venta encontrada"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content),
            @ApiResponse(responseCode = "404", description = "La venta no existe", content = @Content)
    })
    @PreAuthorize("hasAnyRole('VETERINARIO','ADMIN')")
    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<Venta>> obtenerVentaPorId(
            @Parameter(description = "Id de la venta", example = "7") @PathVariable Long id) {
        return ventaService.obtenerVentaPorId(id)
                .map(assembler::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * GET /api/ventas/usuario/{usuarioId}
     * Seguridad: VETERINARIO/ADMIN, o el propio cliente.
     */
    @Operation(summary = "Compras de un cliente",
            description = "Historial de compras del cliente. Roles: VETERINARIO, ADMIN o el propio CLIENTE.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Compras del cliente"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "Intenta ver las compras de otra persona", content = @Content)
    })
    @PreAuthorize("hasAnyRole('VETERINARIO','ADMIN') or @authz.esUsuario(#usuarioId)")
    @GetMapping("/usuario/{usuarioId}")
    public ResponseEntity<CollectionModel<EntityModel<Venta>>> listarVentasPorUsuario(
            @Parameter(description = "Id del cliente", example = "3") @PathVariable Long usuarioId) {
        List<EntityModel<Venta>> ventas = ventaService.listarVentasPorUsuario(usuarioId).stream()
                .map(assembler::toModel).toList();
        return ResponseEntity.ok(CollectionModel.of(ventas,
                linkTo(methodOn(VentaController.class).listarVentasPorUsuario(usuarioId)).withSelfRel(),
                linkTo(methodOn(RecompensaController.class).listarRecompensasPorUsuario(usuarioId))
                        .withRel("recompensas-cliente")));
    }

    /**
     * GET /api/ventas
     * Seguridad: solo ADMIN.
     */
    @Operation(summary = "Listar todas las ventas", description = "Todas las ventas registradas. Rol: ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de ventas (HAL: _embedded.ventas)"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content)
    })
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ResponseEntity<CollectionModel<EntityModel<Venta>>> listarTodasLasVentas() {
        List<EntityModel<Venta>> ventas = ventaService.listarTodasLasVentas().stream().map(assembler::toModel).toList();
        return ResponseEntity.ok(CollectionModel.of(ventas,
                linkTo(methodOn(VentaController.class).listarTodasLasVentas()).withSelfRel()));
    }
}
