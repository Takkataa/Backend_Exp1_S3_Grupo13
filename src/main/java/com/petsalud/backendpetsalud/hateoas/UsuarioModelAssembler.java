package com.petsalud.backendpetsalud.hateoas;

import com.petsalud.backendpetsalud.controller.CitaController;
import com.petsalud.backendpetsalud.controller.MascotaController;
import com.petsalud.backendpetsalud.controller.NotificacionController;
import com.petsalud.backendpetsalud.controller.RecompensaController;
import com.petsalud.backendpetsalud.controller.UsuarioController;
import com.petsalud.backendpetsalud.controller.VentaController;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * Convierte un Usuario en un EntityModel con enlaces HATEOAS.
 *
 * Enlaces comunes: self, usuarios (listado), actualizar y notificaciones.
 * El rol decide el resto: un CLIENTE recibe sus mascotas, compras y recompensas; un VETERINARIO recibe
 * su agenda de citas. Así, desde el perfil de cada usuario el cliente de la API llega a lo que le corresponde.
 */
@Component
public class UsuarioModelAssembler implements RepresentationModelAssembler<Usuario, EntityModel<Usuario>> {

    @Override
    public EntityModel<Usuario> toModel(Usuario usuario) {
        Long id = usuario.getId();
        EntityModel<Usuario> model = EntityModel.of(usuario,
                linkTo(methodOn(UsuarioController.class).obtenerUsuarioPorId(id)).withSelfRel(),
                linkTo(methodOn(UsuarioController.class).listarUsuarios()).withRel("usuarios"),
                linkTo(methodOn(UsuarioController.class).actualizarUsuario(id, null)).withRel("actualizar"),
                linkTo(methodOn(NotificacionController.class).listarNotificacionesPorUsuario(id)).withRel("notificaciones"));

        if (usuario.getRol() == Rol.CLIENTE) {
            model.add(linkTo(methodOn(MascotaController.class).listarMascotasPorPropietario(id)).withRel("mascotas"));
            model.add(linkTo(methodOn(VentaController.class).listarVentasPorUsuario(id)).withRel("compras"));
            model.add(linkTo(methodOn(RecompensaController.class).listarRecompensasPorUsuario(id)).withRel("recompensas"));
        } else if (usuario.getRol() == Rol.VETERINARIO) {
            model.add(linkTo(methodOn(CitaController.class).listarCitasPorVeterinario(id)).withRel("agenda"));
        }
        return model;
    }
}
