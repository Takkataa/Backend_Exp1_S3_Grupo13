package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.hateoas.MascotaModelAssembler;
import com.petsalud.backendpetsalud.service.MascotaService;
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
 * Endpoints REST de mascotas (/api/mascotas).
 * Cada mascota se devuelve con enlaces HATEOAS a su propietario, citas y expedientes (ver MascotaModelAssembler).
 */
@Tag(name = "Mascotas")
@RestController
@RequestMapping("/api/mascotas")
public class MascotaController {

    private static final String EJEMPLO_MASCOTA = """
            {"nombre": "Firulais", "especie": "Perro", "raza": "Quiltro", "fechaNacimiento": "2021-03-15", "sexo": "M"}
            """;

    // Servicio con la lógica de negocio.
    @Autowired
    private MascotaService mascotaService;

    // Agrega los enlaces HATEOAS a cada mascota.
    @Autowired
    private MascotaModelAssembler assembler;

    /**
     * GET /api/mascotas
     * Seguridad: VETERINARIO/ADMIN.
     */
    @Operation(summary = "Listar todas las mascotas",
            description = "Devuelve todas las mascotas registradas con sus enlaces HATEOAS. Roles: VETERINARIO o ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de mascotas (HAL: _embedded.mascotas)"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content)
    })
    @PreAuthorize("hasAnyRole('VETERINARIO','ADMIN')")
    @GetMapping
    public ResponseEntity<CollectionModel<EntityModel<Mascota>>> listarMascotas() {
        List<EntityModel<Mascota>> mascotas = mascotaService.listarMascotas().stream().map(assembler::toModel).toList();
        return ResponseEntity.ok(CollectionModel.of(mascotas,
                linkTo(methodOn(MascotaController.class).listarMascotas()).withSelfRel()));
    }

    /**
     * POST /api/mascotas/propietario/{propietarioId}
     * Seguridad: VETERINARIO/ADMIN, o el propio cliente registrando sus mascotas.
     */
    @Operation(summary = "Registrar una mascota",
            description = "Crea la mascota y la asigna al propietario indicado en la ruta. "
                    + "Roles: VETERINARIO, ADMIN o el propio CLIENTE (solo a su nombre).")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Mascota creada"),
            @ApiResponse(responseCode = "400", description = "El propietario no existe", content = @Content),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "Intenta registrar una mascota a nombre de otra persona",
                    content = @Content)
    })
    @PreAuthorize("hasAnyRole('VETERINARIO','ADMIN') or @authz.esUsuario(#propietarioId)")
    @PostMapping("/propietario/{propietarioId}")
    public ResponseEntity<EntityModel<Mascota>> registrarMascota(
            @Parameter(description = "Id del propietario", example = "3") @PathVariable Long propietarioId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Datos de la mascota",
                    content = @Content(examples = @ExampleObject(name = "Perro", value = EJEMPLO_MASCOTA)))
            @RequestBody Mascota mascota) {
        Mascota nuevaMascota = mascotaService.registrarMascota(mascota, propietarioId);
        EntityModel<Mascota> model = assembler.toModel(nuevaMascota);
        return ResponseEntity.created(model.getRequiredLink(IanaLinkRelations.SELF).toUri()).body(model);
    }

    /**
     * GET /api/mascotas/{id}
     * Seguridad: VETERINARIO/ADMIN, o el dueño de la mascota.
     */
    @Operation(summary = "Obtener una mascota",
            description = "Devuelve la mascota con enlaces a su propietario, citas, expedientes y a la acción de agendar "
                    + "una cita. Roles: VETERINARIO, ADMIN o el CLIENTE dueño.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Mascota encontrada"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "No es dueño de la mascota ni tiene un rol autorizado",
                    content = @Content),
            @ApiResponse(responseCode = "404", description = "La mascota no existe", content = @Content)
    })
    @PreAuthorize("hasAnyRole('VETERINARIO','ADMIN') or @authz.esDuenoMascota(#id)")
    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<Mascota>> obtenerMascotaPorId(
            @Parameter(description = "Id de la mascota", example = "1") @PathVariable Long id) {
        return mascotaService.obtenerMascotaPorId(id)
                .map(assembler::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * PUT /api/mascotas/{id}
     * Seguridad: VETERINARIO/ADMIN, o el dueño de la mascota.
     */
    @Operation(summary = "Actualizar una mascota",
            description = "Modifica los datos de la mascota; el propietario no cambia. "
                    + "Roles: VETERINARIO, ADMIN o el CLIENTE dueño.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Mascota actualizada"),
            @ApiResponse(responseCode = "400", description = "La mascota no existe", content = @Content),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "No es dueño de la mascota ni tiene un rol autorizado",
                    content = @Content)
    })
    @PreAuthorize("hasAnyRole('VETERINARIO','ADMIN') or @authz.esDuenoMascota(#id)")
    @PutMapping("/{id}")
    public ResponseEntity<EntityModel<Mascota>> actualizarMascota(
            @Parameter(description = "Id de la mascota", example = "1") @PathVariable Long id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Nuevos datos de la mascota",
                    content = @Content(examples = @ExampleObject(name = "Perro", value = EJEMPLO_MASCOTA)))
            @RequestBody Mascota mascota) {
        Mascota mascotaActualizada = mascotaService.actualizarMascota(id, mascota);
        return ResponseEntity.ok(assembler.toModel(mascotaActualizada));
    }

    /**
     * DELETE /api/mascotas/{id}
     * Seguridad: solo ADMIN.
     */
    @Operation(summary = "Eliminar una mascota",
            description = "Elimina la mascota junto con sus citas y expedientes. Rol: ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Mascota eliminada"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content)
    })
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarMascota(
            @Parameter(description = "Id de la mascota", example = "1") @PathVariable Long id) {
        mascotaService.eliminarMascota(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * GET /api/mascotas/propietario/{propietarioId}
     * Seguridad: VETERINARIO/ADMIN, o el propio propietario.
     */
    @Operation(summary = "Mascotas de un propietario",
            description = "Lista las mascotas de un cliente. Roles: VETERINARIO, ADMIN o el propio CLIENTE.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Mascotas del propietario"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "Intenta ver las mascotas de otra persona", content = @Content)
    })
    @PreAuthorize("hasAnyRole('VETERINARIO','ADMIN') or @authz.esUsuario(#propietarioId)")
    @GetMapping("/propietario/{propietarioId}")
    public ResponseEntity<CollectionModel<EntityModel<Mascota>>> listarMascotasPorPropietario(
            @Parameter(description = "Id del propietario", example = "3") @PathVariable Long propietarioId) {
        List<EntityModel<Mascota>> mascotas = mascotaService.listarMascotasPorPropietario(propietarioId).stream()
                .map(assembler::toModel).toList();
        return ResponseEntity.ok(CollectionModel.of(mascotas,
                linkTo(methodOn(MascotaController.class).listarMascotasPorPropietario(propietarioId)).withSelfRel(),
                linkTo(methodOn(UsuarioController.class).obtenerUsuarioPorId(propietarioId)).withRel("propietario")));
    }
}
