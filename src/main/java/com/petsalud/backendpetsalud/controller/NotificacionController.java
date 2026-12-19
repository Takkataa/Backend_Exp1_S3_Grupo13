package com.petsalud.backendpetsalud.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.petsalud.backendpetsalud.entity.Notificacion;
import com.petsalud.backendpetsalud.hateoas.NotificacionModelAssembler;
import com.petsalud.backendpetsalud.service.NotificacionService;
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
 * Endpoints REST de notificaciones (/api/notificaciones).
 */
@Tag(name = "Notificaciones")
@RestController
@RequestMapping("/api/notificaciones")
public class NotificacionController {

    // Servicio con la lógica de negocio.
    @Autowired
    private NotificacionService notificacionService;

    // Agrega los enlaces HATEOAS a cada notificación.
    @Autowired
    private NotificacionModelAssembler assembler;

    /**
     * POST /api/notificaciones/usuario/{usuarioId}
     * Seguridad: VETERINARIO/ADMIN.
     */
    @Operation(summary = "Enviar una notificación",
            description = "Envía un recordatorio, promoción o evento a un usuario. Queda como no leída. Roles: VETERINARIO o ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Notificación enviada"),
            @ApiResponse(responseCode = "400", description = "El usuario no existe", content = @Content),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content)
    })
    @PreAuthorize("hasAnyRole('VETERINARIO','ADMIN')")
    @PostMapping("/usuario/{usuarioId}")
    public ResponseEntity<EntityModel<Notificacion>> enviarNotificacion(
            @Parameter(description = "Id del usuario", example = "3") @PathVariable Long usuarioId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Mensaje y tipo",
                    content = @Content(examples = @ExampleObject(name = "Recordatorio", value = "{\"mensaje\": \"Recordatorio: control de Firulais el 15/12 a las 10:30\", \"tipo\": \"Recordatorio\"}")))
            @RequestBody Notificacion notificacion) {
        Notificacion nuevaNotificacion = notificacionService.enviarNotificacion(usuarioId, notificacion);
        return ResponseEntity.ok(assembler.toModel(nuevaNotificacion));
    }

    /**
     * GET /api/notificaciones/{id}
     * Seguridad: VETERINARIO/ADMIN, o el destinatario.
     */
    @Operation(summary = "Obtener una notificación",
            description = "Roles: VETERINARIO, ADMIN o el destinatario.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Notificación encontrada"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "No es el destinatario ni tiene un rol autorizado", content = @Content),
            @ApiResponse(responseCode = "404", description = "La notificación no existe", content = @Content)
    })
    @PreAuthorize("hasAnyRole('VETERINARIO','ADMIN') or @authz.esDuenoNotificacion(#id)")
    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<Notificacion>> obtenerNotificacionPorId(@Parameter(description = "Id de la notificación", example = "4") @PathVariable Long id) {
        return notificacionService.obtenerNotificacionPorId(id)
                .map(assembler::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * GET /api/notificaciones/usuario/{usuarioId}
     * Seguridad: ADMIN, o el propio usuario.
     */
    @Operation(summary = "Bandeja de un usuario",
            description = "Todas las notificaciones del usuario. Roles: ADMIN o el propio usuario.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Notificaciones del usuario"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "Intenta ver las notificaciones de otra persona", content = @Content)
    })
    @PreAuthorize("hasRole('ADMIN') or @authz.esUsuario(#usuarioId)")
    @GetMapping("/usuario/{usuarioId}")
    public ResponseEntity<CollectionModel<EntityModel<Notificacion>>> listarNotificacionesPorUsuario(@Parameter(description = "Id del usuario", example = "3") @PathVariable Long usuarioId) {
        List<EntityModel<Notificacion>> notificaciones = notificacionService.listarNotificacionesPorUsuario(usuarioId)
                .stream().map(assembler::toModel).toList();
        return ResponseEntity.ok(CollectionModel.of(notificaciones,
                linkTo(methodOn(NotificacionController.class).listarNotificacionesPorUsuario(usuarioId)).withSelfRel(),
                linkTo(methodOn(NotificacionController.class).listarNotificacionesNoLeidas(usuarioId)).withRel("no-leidas")));
    }

    /**
     * GET /api/notificaciones/usuario/{usuarioId}/no-leidas
     * Seguridad: ADMIN, o el propio usuario.
     */
    @Operation(summary = "Notificaciones no leídas",
            description = "Roles: ADMIN o el propio usuario.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Notificaciones pendientes"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "Intenta ver las notificaciones de otra persona", content = @Content)
    })
    @PreAuthorize("hasRole('ADMIN') or @authz.esUsuario(#usuarioId)")
    @GetMapping("/usuario/{usuarioId}/no-leidas")
    public ResponseEntity<CollectionModel<EntityModel<Notificacion>>> listarNotificacionesNoLeidas(@Parameter(description = "Id del usuario", example = "3") @PathVariable Long usuarioId) {
        List<EntityModel<Notificacion>> notificaciones = notificacionService.listarNotificacionesNoLeidas(usuarioId)
                .stream().map(assembler::toModel).toList();
        return ResponseEntity.ok(CollectionModel.of(notificaciones,
                linkTo(methodOn(NotificacionController.class).listarNotificacionesNoLeidas(usuarioId)).withSelfRel(),
                linkTo(methodOn(NotificacionController.class).listarNotificacionesPorUsuario(usuarioId)).withRel("notificaciones")));
    }

    /**
     * PUT /api/notificaciones/{id}/leida
     * Seguridad: VETERINARIO/ADMIN, o el destinatario.
     */
    @Operation(summary = "Marcar como leída",
            description = "Roles: VETERINARIO, ADMIN o el destinatario.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Marcada como leída"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "No es el destinatario ni tiene un rol autorizado", content = @Content)
    })
    @PreAuthorize("hasAnyRole('VETERINARIO','ADMIN') or @authz.esDuenoNotificacion(#id)")
    @PutMapping("/{id}/leida")
    public ResponseEntity<Void> marcarComoLeida(@Parameter(description = "Id de la notificación", example = "4") @PathVariable Long id) {
        notificacionService.marcarComoLeida(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * DELETE /api/notificaciones/{id}
     * Seguridad: solo ADMIN.
     */
    @Operation(summary = "Eliminar una notificación",
            description = "Rol: ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Notificación eliminada"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content)
    })
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarNotificacion(@Parameter(description = "Id de la notificación", example = "4") @PathVariable Long id) {
        notificacionService.eliminarNotificacion(id);
        return ResponseEntity.noContent().build();
    }
}
