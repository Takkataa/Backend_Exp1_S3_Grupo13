package com.petsalud.backendpetsalud.hateoas;

import com.petsalud.backendpetsalud.controller.RecompensaController;
import com.petsalud.backendpetsalud.controller.UsuarioController;
import com.petsalud.backendpetsalud.controller.VentaController;
import com.petsalud.backendpetsalud.entity.Recompensa;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * Convierte una Recompensa en un EntityModel con enlaces HATEOAS.
 *
 * Enlaces: self, recompensas-usuario, usuario y compras-usuario (las compras que generan puntos).
 */
@Component
public class RecompensaModelAssembler implements RepresentationModelAssembler<Recompensa, EntityModel<Recompensa>> {

    @Override
    public EntityModel<Recompensa> toModel(Recompensa recompensa) {
        EntityModel<Recompensa> model = EntityModel.of(recompensa,
                linkTo(methodOn(RecompensaController.class).obtenerRecompensaPorId(recompensa.getId())).withSelfRel());

        if (recompensa.getUsuario() != null && recompensa.getUsuario().getId() != null) {
            Long usuarioId = recompensa.getUsuario().getId();
            model.add(linkTo(methodOn(RecompensaController.class).listarRecompensasPorUsuario(usuarioId))
                    .withRel("recompensas-usuario"));
            model.add(linkTo(methodOn(UsuarioController.class).obtenerUsuarioPorId(usuarioId)).withRel("usuario"));
            model.add(linkTo(methodOn(VentaController.class).listarVentasPorUsuario(usuarioId)).withRel("compras-usuario"));
        }
        return model;
    }
}
