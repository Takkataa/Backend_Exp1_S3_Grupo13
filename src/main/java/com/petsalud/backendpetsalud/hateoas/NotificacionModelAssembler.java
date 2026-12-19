package com.petsalud.backendpetsalud.hateoas;

import com.petsalud.backendpetsalud.controller.NotificacionController;
import com.petsalud.backendpetsalud.controller.UsuarioController;
import com.petsalud.backendpetsalud.entity.Notificacion;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * Convierte una Notificacion en un EntityModel con enlaces HATEOAS.
 *
 * Enlaces: self, notificaciones (bandeja del destinatario), no-leidas, usuario y la acción marcar-leida.
 * marcar-leida solo aparece mientras la notificación no se ha leído: una vez leída, la acción ya no tiene
 * sentido y el cliente de la API deja de recibirla, igual que las acciones de una cita finalizada.
 */
@Component
public class NotificacionModelAssembler implements RepresentationModelAssembler<Notificacion, EntityModel<Notificacion>> {

    @Override
    public EntityModel<Notificacion> toModel(Notificacion notificacion) {
        EntityModel<Notificacion> model = EntityModel.of(notificacion,
                linkTo(methodOn(NotificacionController.class).obtenerNotificacionPorId(notificacion.getId())).withSelfRel());

        if (notificacion.getUsuario() != null && notificacion.getUsuario().getId() != null) {
            Long usuarioId = notificacion.getUsuario().getId();
            model.add(linkTo(methodOn(NotificacionController.class).listarNotificacionesPorUsuario(usuarioId))
                    .withRel("notificaciones"));
            model.add(linkTo(methodOn(NotificacionController.class).listarNotificacionesNoLeidas(usuarioId))
                    .withRel("no-leidas"));
            model.add(linkTo(methodOn(UsuarioController.class).obtenerUsuarioPorId(usuarioId)).withRel("usuario"));
        }

        // Acción disponible solo mientras la notificación está pendiente (PUT /api/notificaciones/{id}/leida).
        if (!Boolean.TRUE.equals(notificacion.getLeida())) {
            model.add(linkTo(methodOn(NotificacionController.class).marcarComoLeida(notificacion.getId()))
                    .withRel("marcar-leida"));
        }
        return model;
    }
}
