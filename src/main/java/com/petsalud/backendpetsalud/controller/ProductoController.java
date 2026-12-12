package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.hateoas.ProductoModelAssembler;
import com.petsalud.backendpetsalud.service.ProductoService;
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
 * Endpoints REST del inventario de productos (/api/productos).
 * Cada producto incluye enlaces HATEOAS al catálogo y a su categoría (ver ProductoModelAssembler).
 */
@Tag(name = "Productos")
@RestController
@RequestMapping("/api/productos")
public class ProductoController {

    private static final String EJEMPLO_PRODUCTO = """
            {"nombre": "Alimento Premium Adulto 15 kg", "descripcion": "Alimento seco para perros adultos",
             "precio": 15990, "stock": 20, "categoria": "Alimentos"}
            """;

    // Servicio con la lógica de negocio.
    @Autowired
    private ProductoService productoService;

    // Agrega los enlaces HATEOAS a cada producto.
    @Autowired
    private ProductoModelAssembler assembler;

    /**
     * POST /api/productos
     * Seguridad: VETERINARIO/ADMIN.
     */
    @Operation(summary = "Agregar un producto", description = "Agrega un producto al inventario. Roles: VETERINARIO o ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Producto creado"),
            @ApiResponse(responseCode = "400", description = "Ya existe un producto con ese nombre", content = @Content),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content)
    })
    @PreAuthorize("hasAnyRole('VETERINARIO','ADMIN')")
    @PostMapping
    public ResponseEntity<EntityModel<Producto>> agregarProducto(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Datos del producto",
                    content = @Content(examples = @ExampleObject(name = "Alimento", value = EJEMPLO_PRODUCTO)))
            @RequestBody Producto producto) {
        Producto nuevoProducto = productoService.agregarProducto(producto);
        EntityModel<Producto> model = assembler.toModel(nuevoProducto);
        return ResponseEntity.created(model.getRequiredLink(IanaLinkRelations.SELF).toUri()).body(model);
    }

    /**
     * GET /api/productos/{id}
     * Seguridad: cualquier usuario autenticado (catálogo).
     */
    @Operation(summary = "Obtener un producto",
            description = "Devuelve el producto con enlaces al catálogo y a su categoría. Roles: cualquier usuario autenticado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto encontrado"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "404", description = "El producto no existe", content = @Content)
    })
    @PreAuthorize("hasAnyRole('CLIENTE','VETERINARIO','ADMIN')")
    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<Producto>> obtenerProductoPorId(
            @Parameter(description = "Id del producto", example = "3") @PathVariable Long id) {
        return productoService.obtenerProductoPorId(id)
                .map(assembler::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * PUT /api/productos/{id}
     * Seguridad: VETERINARIO/ADMIN.
     */
    @Operation(summary = "Actualizar un producto",
            description = "Cambia los datos, el precio o el stock del producto. Roles: VETERINARIO o ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto actualizado"),
            @ApiResponse(responseCode = "400", description = "El producto no existe", content = @Content),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content)
    })
    @PreAuthorize("hasAnyRole('VETERINARIO','ADMIN')")
    @PutMapping("/{id}")
    public ResponseEntity<EntityModel<Producto>> actualizarProducto(
            @Parameter(description = "Id del producto", example = "3") @PathVariable Long id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Nuevos datos del producto",
                    content = @Content(examples = @ExampleObject(name = "Alimento", value = EJEMPLO_PRODUCTO)))
            @RequestBody Producto producto) {
        Producto productoActualizado = productoService.actualizarProducto(id, producto);
        return ResponseEntity.ok(assembler.toModel(productoActualizado));
    }

    /**
     * DELETE /api/productos/{id}
     * Seguridad: solo ADMIN.
     */
    @Operation(summary = "Eliminar un producto", description = "Rol: ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Producto eliminado"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content)
    })
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarProducto(
            @Parameter(description = "Id del producto", example = "3") @PathVariable Long id) {
        productoService.eliminarProducto(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * GET /api/productos
     * Seguridad: cualquier usuario autenticado (catálogo).
     */
    @Operation(summary = "Catálogo de productos", description = "Lista todos los productos. Roles: cualquier usuario autenticado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Catálogo (HAL: _embedded.productos)"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content)
    })
    @PreAuthorize("hasAnyRole('CLIENTE','VETERINARIO','ADMIN')")
    @GetMapping
    public ResponseEntity<CollectionModel<EntityModel<Producto>>> listarProductos() {
        List<EntityModel<Producto>> productos = productoService.listarProductos().stream().map(assembler::toModel).toList();
        return ResponseEntity.ok(CollectionModel.of(productos,
                linkTo(methodOn(ProductoController.class).listarProductos()).withSelfRel(),
                linkTo(methodOn(ProductoController.class).listarProductos()).withRel("crear-producto")));
    }

    /**
     * GET /api/productos/categoria?categoria=...
     * Seguridad: cualquier usuario autenticado.
     */
    @Operation(summary = "Productos por categoría",
            description = "Filtra el catálogo por categoría (Medicamentos, Accesorios o Alimentos). "
                    + "Roles: cualquier usuario autenticado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Productos de la categoría"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content)
    })
    @PreAuthorize("hasAnyRole('CLIENTE','VETERINARIO','ADMIN')")
    @GetMapping("/categoria")
    public ResponseEntity<CollectionModel<EntityModel<Producto>>> listarProductosPorCategoria(
            @Parameter(description = "Categoría", example = "Alimentos") @RequestParam String categoria) {
        List<EntityModel<Producto>> productos = productoService.listarProductosPorCategoria(categoria).stream()
                .map(assembler::toModel).toList();
        return ResponseEntity.ok(CollectionModel.of(productos,
                linkTo(methodOn(ProductoController.class).listarProductosPorCategoria(categoria)).withSelfRel(),
                linkTo(methodOn(ProductoController.class).listarProductos()).withRel("productos")));
    }

    /**
     * GET /api/productos/stock-bajo?cantidad=...
     * Seguridad: VETERINARIO/ADMIN (información interna de inventario).
     */
    @Operation(summary = "Productos con stock bajo",
            description = "Productos con menos unidades que la cantidad indicada, para reabastecer. Roles: VETERINARIO o ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Productos por reabastecer"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content)
    })
    @PreAuthorize("hasAnyRole('VETERINARIO','ADMIN')")
    @GetMapping("/stock-bajo")
    public ResponseEntity<CollectionModel<EntityModel<Producto>>> listarProductosConStockBajo(
            @Parameter(description = "Umbral de stock", example = "5") @RequestParam Integer cantidad) {
        List<EntityModel<Producto>> productos = productoService.listarProductosConStockBajo(cantidad).stream()
                .map(assembler::toModel).toList();
        return ResponseEntity.ok(CollectionModel.of(productos,
                linkTo(methodOn(ProductoController.class).listarProductosConStockBajo(cantidad)).withSelfRel()));
    }
}
