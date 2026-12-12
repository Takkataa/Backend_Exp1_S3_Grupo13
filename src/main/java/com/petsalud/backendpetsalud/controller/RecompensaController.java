package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Recompensa;
import com.petsalud.backendpetsalud.hateoas.RecompensaModelAssembler;
import com.petsalud.backendpetsalud.service.RecompensaService;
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
 * Endpoints REST del programa de fidelización (/api/recompensas).
 * Cada recompensa incluye enlaces HATEOAS al usuario, a sus puntos y a sus compras (ver RecompensaModelAssembler).
 */
@Tag(name = "Recompensas")
@RestController
@RequestMapping("/api/recompensas")
public class RecompensaController {

    // Servicio con la lógica de negocio.
    @Autowired
    private RecompensaService recompensaService;

    // Agrega los enlaces HATEOAS a cada recompensa.
    @Autowired
    private RecompensaModelAssembler assembler;

    /**
     * POST /api/recompensas/usuario/{usuarioId}
     * Seguridad: VETERINARIO/ADMIN.
     */
    @Operation(summary = "Otorgar puntos",
            description = "Registra puntos de fidelización para un cliente. Un cliente no puede asignarse puntos. "
                    + "Roles: VETERINARIO o ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Recompensa creada"),
            @ApiResponse(responseCode = "400", description = "El usuario no existe", content = @Content),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content)
    })
    @PreAuthorize("hasAnyRole('VETERINARIO','ADMIN')")
    @PostMapping("/usuario/{usuarioId}")
    public ResponseEntity<EntityModel<Recompensa>> agregarRecompensa(
            @Parameter(description = "Id del cliente", example = "3") @PathVariable Long usuarioId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Puntos y motivo",
                    content = @Content(examples = @ExampleObject(name = "Compra",
                            value = "{\"puntos\": 150, \"descripcion\": \"Compra superior a $15.000\"}")))
            @RequestBody Recompensa recompensa) {
        Recompensa nuevaRecompensa = recompensaService.agregarRecompensa(usuarioId, recompensa);
        EntityModel<Recompensa> model = assembler.toModel(nuevaRecompensa);
        return ResponseEntity.created(model.getRequiredLink(IanaLinkRelations.SELF).toUri()).body(model);
    }

    /**
     * GET /api/recompensas/{id}
     * Seguridad: VETERINARIO/ADMIN.
     */
    @Operation(summary = "Obtener una recompensa",
            description = "Devuelve la recompensa con enlaces al usuario, a sus puntos y a sus compras. "
                    + "Roles: VETERINARIO o ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Recompensa encontrada"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content),
            @ApiResponse(responseCode = "404", description = "La recompensa no existe", content = @Content)
    })
    @PreAuthorize("hasAnyRole('VETERINARIO','ADMIN')")
    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<Recompensa>> obtenerRecompensaPorId(
            @Parameter(description = "Id de la recompensa", example = "2") @PathVariable Long id) {
        return recompensaService.obtenerRecompensaPorId(id)
                .map(assembler::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * GET /api/recompensas/usuario/{usuarioId}
     * Seguridad: VETERINARIO/ADMIN, o el propio usuario.
     */
    @Operation(summary = "Puntos de un cliente",
            description = "Recompensas acumuladas por el cliente. Roles: VETERINARIO, ADMIN o el propio CLIENTE.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Recompensas del cliente"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "Intenta ver los puntos de otra persona", content = @Content)
    })
    @PreAuthorize("hasAnyRole('VETERINARIO','ADMIN') or @authz.esUsuario(#usuarioId)")
    @GetMapping("/usuario/{usuarioId}")
    public ResponseEntity<CollectionModel<EntityModel<Recompensa>>> listarRecompensasPorUsuario(
            @Parameter(description = "Id del cliente", example = "3") @PathVariable Long usuarioId) {
        List<EntityModel<Recompensa>> recompensas = recompensaService.listarRecompensasPorUsuario(usuarioId).stream()
                .map(assembler::toModel).toList();
        return ResponseEntity.ok(CollectionModel.of(recompensas,
                linkTo(methodOn(RecompensaController.class).listarRecompensasPorUsuario(usuarioId)).withSelfRel(),
                linkTo(methodOn(VentaController.class).listarVentasPorUsuario(usuarioId)).withRel("compras-usuario")));
    }

    /**
     * DELETE /api/recompensas/{id}
     * Seguridad: solo ADMIN.
     */
    @Operation(summary = "Eliminar una recompensa", description = "Rol: ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Recompensa eliminada"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content)
    })
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarRecompensa(
            @Parameter(description = "Id de la recompensa", example = "2") @PathVariable Long id) {
        recompensaService.eliminarRecompensa(id);
        return ResponseEntity.noContent().build();
    }
}
