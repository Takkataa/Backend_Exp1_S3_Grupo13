package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.hateoas.CitaModelAssembler;
import com.petsalud.backendpetsalud.service.CitaService;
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
import org.springframework.hateoas.IanaLinkRelations;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * Endpoints REST de citas veterinarias (/api/citas).
 * Las respuestas usan HATEOAS: cada cita incluye enlaces a su mascota, a los expedientes de la mascota
 * y a las acciones disponibles (ver CitaModelAssembler).
 */
@Tag(name = "Citas")
@RestController
@RequestMapping("/api/citas")
public class CitaController {

    // Servicio con la lógica de negocio.
    @Autowired
    private CitaService citaService;

    // Agrega los enlaces HATEOAS a cada cita.
    @Autowired
    private CitaModelAssembler assembler;

    /**
     * GET /api/citas
     * Seguridad: VETERINARIO/ADMIN.
     */
    @Operation(summary = "Listar todas las citas",
            description = "Devuelve todas las citas registradas, cada una con sus enlaces HATEOAS. Roles: VETERINARIO o ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de citas (HAL: _embedded.citas)"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content)
    })
    @PreAuthorize("hasAnyRole('VETERINARIO','ADMIN')")
    @GetMapping
    public ResponseEntity<CollectionModel<EntityModel<Cita>>> listarCitas() {
        List<EntityModel<Cita>> citas = citaService.listarTodasLasCitas().stream().map(assembler::toModel).toList();
        return ResponseEntity.ok(CollectionModel.of(citas,
                linkTo(methodOn(CitaController.class).listarCitas()).withSelfRel(),
                linkTo(methodOn(CitaController.class).listarCitas()).withRel("crear-cita")));
    }

    /**
     * POST /api/citas
     * Agenda una cita. La fecha llega en formato ISO 8601 (ej: 2026-12-01T10:30:00).
     * Seguridad: VETERINARIO/ADMIN, o un CLIENTE que sea dueño de la mascota.
     */
    @Operation(summary = "Agendar una cita",
            description = "Crea una cita en estado \"Agendada\". La respuesta incluye la cabecera Location con la URL "
                    + "de la nueva cita. El veterinario no puede tener dos citas activas a la misma hora. "
                    + "Roles: VETERINARIO, ADMIN o el CLIENTE dueño de la mascota.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Cita creada"),
            @ApiResponse(responseCode = "400", description = "Fecha con formato inválido, o la mascota o el veterinario "
                    + "no existen (cuerpo application/problem+json)", content = @Content),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "No es dueño de la mascota ni tiene un rol autorizado",
                    content = @Content),
            @ApiResponse(responseCode = "409", description = "El veterinario ya tiene una cita en ese horario",
                    content = @Content)
    })
    @PreAuthorize("hasAnyRole('VETERINARIO','ADMIN') or (hasRole('CLIENTE') and @authz.esDuenoMascota(#mascotaId))")
    @PostMapping
    public ResponseEntity<EntityModel<Cita>> agendarCita(
            @Parameter(description = "Id de la mascota", example = "1") @RequestParam Long mascotaId,
            @Parameter(description = "Id del veterinario", example = "2") @RequestParam Long veterinarioId,
            @Parameter(description = "Fecha y hora ISO 8601", example = "2026-12-15T10:30:00") @RequestParam String fechaHora,
            @Parameter(description = "Motivo de la consulta", example = "Vacuna antirrábica") @RequestParam String motivo) {
        LocalDateTime fechaHoraParsed = LocalDateTime.parse(fechaHora);
        Cita nuevaCita = citaService.agendarCita(mascotaId, veterinarioId, fechaHoraParsed, motivo);
        EntityModel<Cita> model = assembler.toModel(nuevaCita);
        return ResponseEntity.created(model.getRequiredLink(IanaLinkRelations.SELF).toUri()).body(model);
    }

    /**
     * GET /api/citas/{id}
     * Seguridad: VETERINARIO/ADMIN.
     */
    @Operation(summary = "Obtener una cita",
            description = "Devuelve la cita con enlaces a su mascota, expedientes, agenda del veterinario y acciones. "
                    + "Roles: VETERINARIO o ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cita encontrada"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content),
            @ApiResponse(responseCode = "404", description = "La cita no existe", content = @Content)
    })
    @PreAuthorize("hasAnyRole('VETERINARIO','ADMIN')")
    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<Cita>> obtenerCitaPorId(
            @Parameter(description = "Id de la cita", example = "10") @PathVariable Long id) {
        return citaService.obtenerCitaPorId(id)
                .map(assembler::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * PUT /api/citas/{id}/estado
     * Seguridad: VETERINARIO/ADMIN.
     */
    @Operation(summary = "Cambiar el estado de una cita",
            description = "Cambia el estado de una cita Agendada a Completada o Cancelada. Completada y Cancelada son "
                    + "estados finales. Roles: VETERINARIO o ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Estado actualizado"),
            @ApiResponse(responseCode = "400", description = "La cita no existe o el estado no es Agendada, Completada "
                    + "ni Cancelada", content = @Content),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content),
            @ApiResponse(responseCode = "409", description = "La cita ya está Completada o Cancelada", content = @Content)
    })
    @PreAuthorize("hasAnyRole('VETERINARIO','ADMIN')")
    @PutMapping("/{id}/estado")
    public ResponseEntity<EntityModel<Cita>> actualizarEstadoCita(
            @Parameter(description = "Id de la cita", example = "10") @PathVariable Long id,
            @Parameter(description = "Nuevo estado: Completada o Cancelada", example = "Completada",
                    schema = @Schema(allowableValues = {"Agendada", "Completada", "Cancelada"}))
            @RequestParam String estado) {
        Cita citaActualizada = citaService.actualizarEstadoCita(id, estado);
        return ResponseEntity.ok(assembler.toModel(citaActualizada));
    }

    /**
     * DELETE /api/citas/{id}
     * Seguridad: VETERINARIO/ADMIN.
     */
    @Operation(summary = "Cancelar una cita",
            description = "La cita no se borra: queda con estado \"Cancelada\" para conservar el historial, y el horario "
                    + "del veterinario se libera. La respuesta ya no trae los enlaces actualizar-estado ni cancelar. "
                    + "Roles: VETERINARIO o ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cita cancelada (se devuelve con estado Cancelada)"),
            @ApiResponse(responseCode = "400", description = "La cita no existe", content = @Content),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content),
            @ApiResponse(responseCode = "409", description = "La cita ya estaba Completada o Cancelada", content = @Content)
    })
    @PreAuthorize("hasAnyRole('VETERINARIO','ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<EntityModel<Cita>> cancelarCita(
            @Parameter(description = "Id de la cita", example = "10") @PathVariable Long id) {
        return ResponseEntity.ok(assembler.toModel(citaService.cancelarCita(id)));
    }

    /**
     * GET /api/citas/mascota/{mascotaId}
     * Seguridad: VETERINARIO/ADMIN, o el dueño de la mascota.
     */
    @Operation(summary = "Citas de una mascota",
            description = "Historial de citas de la mascota. Roles: VETERINARIO, ADMIN o el CLIENTE dueño de la mascota.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Citas de la mascota"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "No es dueño de la mascota ni tiene un rol autorizado",
                    content = @Content)
    })
    @PreAuthorize("hasAnyRole('VETERINARIO','ADMIN') or @authz.esDuenoMascota(#mascotaId)")
    @GetMapping("/mascota/{mascotaId}")
    public ResponseEntity<CollectionModel<EntityModel<Cita>>> listarCitasPorMascota(
            @Parameter(description = "Id de la mascota", example = "1") @PathVariable Long mascotaId) {
        List<EntityModel<Cita>> citas = citaService.listarCitasPorMascota(mascotaId).stream()
                .map(assembler::toModel).toList();
        return ResponseEntity.ok(CollectionModel.of(citas,
                linkTo(methodOn(CitaController.class).listarCitasPorMascota(mascotaId)).withSelfRel(),
                linkTo(methodOn(MascotaController.class).obtenerMascotaPorId(mascotaId)).withRel("mascota")));
    }

    /**
     * GET /api/citas/veterinario/{veterinarioId}
     * Seguridad: VETERINARIO/ADMIN.
     */
    @Operation(summary = "Agenda de un veterinario",
            description = "Citas asignadas a un veterinario. Roles: VETERINARIO o ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Citas del veterinario"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content)
    })
    @PreAuthorize("hasAnyRole('VETERINARIO','ADMIN')")
    @GetMapping("/veterinario/{veterinarioId}")
    public ResponseEntity<CollectionModel<EntityModel<Cita>>> listarCitasPorVeterinario(
            @Parameter(description = "Id del veterinario", example = "2") @PathVariable Long veterinarioId) {
        List<EntityModel<Cita>> citas = citaService.listarCitasPorVeterinario(veterinarioId).stream()
                .map(assembler::toModel).toList();
        return ResponseEntity.ok(CollectionModel.of(citas,
                linkTo(methodOn(CitaController.class).listarCitasPorVeterinario(veterinarioId)).withSelfRel()));
    }

    /**
     * GET /api/citas/entre-fechas?inicio=...&fin=...
     * Seguridad: VETERINARIO/ADMIN.
     */
    @Operation(summary = "Citas entre dos fechas",
            description = "Citas cuya fecha está dentro del rango indicado (ISO 8601). Roles: VETERINARIO o ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Citas del rango"),
            @ApiResponse(responseCode = "400", description = "Fecha con formato inválido", content = @Content),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content)
    })
    @PreAuthorize("hasAnyRole('VETERINARIO','ADMIN')")
    @GetMapping("/entre-fechas")
    public ResponseEntity<CollectionModel<EntityModel<Cita>>> listarCitasEntreFechas(
            @Parameter(description = "Inicio del rango", example = "2026-12-01T00:00:00") @RequestParam String inicio,
            @Parameter(description = "Fin del rango", example = "2026-12-31T23:59:59") @RequestParam String fin) {
        LocalDateTime inicioParsed = LocalDateTime.parse(inicio);
        LocalDateTime finParsed = LocalDateTime.parse(fin);
        List<EntityModel<Cita>> citas = citaService.listarCitasEntreFechas(inicioParsed, finParsed).stream()
                .map(assembler::toModel).toList();
        return ResponseEntity.ok(CollectionModel.of(citas,
                linkTo(methodOn(CitaController.class).listarCitasEntreFechas(inicio, fin)).withSelfRel()));
    }
}
