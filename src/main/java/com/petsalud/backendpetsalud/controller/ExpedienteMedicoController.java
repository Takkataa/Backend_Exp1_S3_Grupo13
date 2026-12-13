package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.hateoas.ExpedienteMedicoModelAssembler;
import com.petsalud.backendpetsalud.service.ExpedienteMedicoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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
 * Endpoints REST del historial médico (/api/expedientes).
 * Son datos clínicos sensibles (Ley 19.628 sobre protección de datos personales), por eso el acceso es restringido.
 * Cada registro incluye enlaces HATEOAS a la mascota y a su historial (ver ExpedienteMedicoModelAssembler).
 */
@Tag(name = "Expedientes médicos")
@RestController
@RequestMapping("/api/expedientes")
public class ExpedienteMedicoController {

    // Servicio con la lógica de negocio.
    @Autowired
    private ExpedienteMedicoService expedienteMedicoService;

    // Agrega los enlaces HATEOAS a cada registro.
    @Autowired
    private ExpedienteMedicoModelAssembler assembler;

    /**
     * GET /api/expedientes
     * Seguridad: VETERINARIO/ADMIN.
     */
    @Operation(summary = "Listar todos los registros clínicos",
            description = "Devuelve todos los registros de los expedientes médicos con enlaces HATEOAS. "
                    + "Roles: VETERINARIO o ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de registros (HAL: _embedded.expedientes)"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content)
    })
    @PreAuthorize("hasAnyRole('VETERINARIO','ADMIN')")
    @GetMapping
    public ResponseEntity<CollectionModel<EntityModel<ExpedienteMedico>>> listarRegistros() {
        List<EntityModel<ExpedienteMedico>> registros = expedienteMedicoService.listarTodosLosRegistros().stream()
                .map(assembler::toModel).toList();
        return ResponseEntity.ok(CollectionModel.of(registros,
                linkTo(methodOn(ExpedienteMedicoController.class).listarRegistros()).withSelfRel(),
                linkTo(methodOn(ExpedienteMedicoController.class).listarRegistros()).withRel("crear-expediente")));
    }

    /**
     * POST /api/expedientes
     * Seguridad: VETERINARIO/ADMIN.
     */
    @Operation(summary = "Agregar un registro clínico",
            description = "Registra una consulta en el expediente de la mascota. Descripción, diagnóstico y tratamiento "
                    + "son obligatorios. La fecha la asigna el servidor. Roles: VETERINARIO o ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Registro creado"),
            @ApiResponse(responseCode = "400", description = "Faltan descripción, diagnóstico o tratamiento (lista en "
                    + "\"errores\"), o la mascota o el veterinario no existen", content = @Content),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "Los clientes no pueden escribir en el expediente",
                    content = @Content)
    })
    @PreAuthorize("hasAnyRole('VETERINARIO','ADMIN')")
    @PostMapping
    public ResponseEntity<EntityModel<ExpedienteMedico>> agregarRegistro(
            @Parameter(description = "Id de la mascota", example = "1") @RequestParam Long mascotaId,
            @Parameter(description = "Id del veterinario", example = "2") @RequestParam Long veterinarioId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Datos clínicos de la consulta",
                    content = @Content(examples = @ExampleObject(name = "Consulta", value = """
                            {"descripcion": "Control anual y vacunación", "diagnostico": "Otitis externa leve",
                             "tratamiento": "Gotas óticas cada 12 horas por 7 días"}
                            """)))
            @Valid @RequestBody ExpedienteMedico registro) {
        ExpedienteMedico nuevoRegistro = expedienteMedicoService.agregarRegistro(mascotaId, veterinarioId, registro);
        EntityModel<ExpedienteMedico> model = assembler.toModel(nuevoRegistro);
        return ResponseEntity.created(model.getRequiredLink(IanaLinkRelations.SELF).toUri()).body(model);
    }

    /**
     * GET /api/expedientes/{id}
     * Seguridad: VETERINARIO/ADMIN.
     */
    @Operation(summary = "Obtener un registro clínico",
            description = "Devuelve el registro con enlaces a la mascota, su historial y sus citas. "
                    + "Roles: VETERINARIO o ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Registro encontrado"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content),
            @ApiResponse(responseCode = "404", description = "El registro no existe", content = @Content)
    })
    @PreAuthorize("hasAnyRole('VETERINARIO','ADMIN')")
    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<ExpedienteMedico>> obtenerRegistroPorId(
            @Parameter(description = "Id del registro", example = "5") @PathVariable Long id) {
        return expedienteMedicoService.obtenerRegistroPorId(id)
                .map(assembler::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * GET /api/expedientes/mascota/{mascotaId}
     * Seguridad: VETERINARIO/ADMIN, o el dueño de la mascota.
     */
    @Operation(summary = "Historial clínico de una mascota",
            description = "Todos los registros de la mascota. Roles: VETERINARIO, ADMIN o el CLIENTE dueño (solo lectura).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Historial de la mascota"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "No es dueño de la mascota ni tiene un rol autorizado",
                    content = @Content)
    })
    @PreAuthorize("hasAnyRole('VETERINARIO','ADMIN') or @authz.esDuenoMascota(#mascotaId)")
    @GetMapping("/mascota/{mascotaId}")
    public ResponseEntity<CollectionModel<EntityModel<ExpedienteMedico>>> listarRegistrosPorMascota(
            @Parameter(description = "Id de la mascota", example = "1") @PathVariable Long mascotaId) {
        List<EntityModel<ExpedienteMedico>> registros = expedienteMedicoService.listarRegistrosPorMascota(mascotaId)
                .stream().map(assembler::toModel).toList();
        return ResponseEntity.ok(CollectionModel.of(registros,
                linkTo(methodOn(ExpedienteMedicoController.class).listarRegistrosPorMascota(mascotaId)).withSelfRel(),
                linkTo(methodOn(MascotaController.class).obtenerMascotaPorId(mascotaId)).withRel("mascota")));
    }

    /**
     * DELETE /api/expedientes/{id}
     * Seguridad: solo ADMIN.
     */
    @Operation(summary = "Eliminar un registro clínico", description = "Rol: ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Registro eliminado"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content)
    })
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarRegistro(
            @Parameter(description = "Id del registro", example = "5") @PathVariable Long id) {
        expedienteMedicoService.eliminarRegistro(id);
        return ResponseEntity.noContent().build();
    }
}
