package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.PedidoProveedor;
import com.petsalud.backendpetsalud.hateoas.PedidoProveedorModelAssembler;
import com.petsalud.backendpetsalud.service.InventarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * Endpoints REST de los pedidos de reposición a proveedor (/api/pedidos-proveedor).
 * Los pedidos se generan automáticamente al vender (ver InventarioService); este controlador permite consultarlos y registrar su recepción.
 */
@Tag(name = "Pedidos a proveedor")
@RestController
@RequestMapping("/api/pedidos-proveedor")
public class PedidoProveedorController {

    @Autowired
    private InventarioService inventarioService;

    @Autowired
    private PedidoProveedorModelAssembler assembler;

    /**
     * GET /api/pedidos-proveedor?estado=Pendiente
     * Seguridad: ADMIN.
     */
    @Operation(summary = "Listar pedidos a proveedor",
            description = "Pedidos generados automáticamente cuando el stock de un producto baja del umbral "
                    + "configurado. Se pueden filtrar por estado. Rol: ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de pedidos (HAL: _embedded.pedidos)"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content)
    })
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ResponseEntity<CollectionModel<EntityModel<PedidoProveedor>>> listarPedidos(
            @Parameter(description = "Filtrar por estado (opcional)", example = "Pendiente",
                    schema = @Schema(allowableValues = {"Pendiente", "Recibido"}))
            @RequestParam(required = false) String estado) {
        List<EntityModel<PedidoProveedor>> pedidos = inventarioService.listarPedidos(estado).stream()
                .map(assembler::toModel)
                .toList();
        return ResponseEntity.ok(CollectionModel.of(pedidos,
                linkTo(methodOn(PedidoProveedorController.class).listarPedidos(estado)).withSelfRel(),
                linkTo(methodOn(ProductoController.class).listarProductos()).withRel("productos")));
    }

    /**
     * GET /api/pedidos-proveedor/{id}
     * Seguridad: ADMIN.
     */
    @Operation(summary = "Obtener un pedido a proveedor",
            description = "Devuelve el pedido con enlaces al producto y, si está pendiente, a la acción recibir. "
                    + "Rol: ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Pedido encontrado"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content),
            @ApiResponse(responseCode = "404", description = "El pedido no existe", content = @Content)
    })
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<PedidoProveedor>> obtenerPedido(
            @Parameter(description = "Id del pedido", example = "1") @PathVariable Long id) {
        return inventarioService.obtenerPedido(id)
                .map(assembler::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * PUT /api/pedidos-proveedor/{id}/recibir
     * Seguridad: ADMIN.
     */
    @Operation(summary = "Registrar la recepción de un pedido",
            description = "Suma la cantidad pedida al stock del producto y marca el pedido como Recibido. "
                    + "Después ya no ofrece el enlace recibir. Rol: ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Pedido recibido y stock actualizado"),
            @ApiResponse(responseCode = "400", description = "El pedido no existe", content = @Content),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content),
            @ApiResponse(responseCode = "409", description = "El pedido ya fue recibido", content = @Content)
    })
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}/recibir")
    public ResponseEntity<EntityModel<PedidoProveedor>> recibirPedido(
            @Parameter(description = "Id del pedido", example = "1") @PathVariable Long id) {
        return ResponseEntity.ok(assembler.toModel(inventarioService.recibirPedido(id)));
    }
}
