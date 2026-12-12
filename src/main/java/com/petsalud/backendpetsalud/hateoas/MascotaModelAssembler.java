package com.petsalud.backendpetsalud.hateoas;

import com.petsalud.backendpetsalud.controller.CitaController;
import com.petsalud.backendpetsalud.controller.ExpedienteMedicoController;
import com.petsalud.backendpetsalud.controller.MascotaController;
import com.petsalud.backendpetsalud.controller.UsuarioController;
import com.petsalud.backendpetsalud.entity.Mascota;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * Convierte una Mascota en un EntityModel con enlaces HATEOAS.
 *
 * Enlaces: self, mascotas (listado), propietario, mascotas-propietario, citas, expedientes
 * y la acción agendar-cita (POST /api/citas?mascotaId=...; faltan veterinarioId, fechaHora y motivo).
 */
@Component
public class MascotaModelAssembler implements RepresentationModelAssembler<Mascota, EntityModel<Mascota>> {

    @Override
    public EntityModel<Mascota> toModel(Mascota mascota) {
        Long id = mascota.getId();
        EntityModel<Mascota> model = EntityModel.of(mascota,
                linkTo(methodOn(MascotaController.class).obtenerMascotaPorId(id)).withSelfRel(),
                linkTo(methodOn(MascotaController.class).listarMascotas()).withRel("mascotas"),
                linkTo(methodOn(CitaController.class).listarCitasPorMascota(id)).withRel("citas"),
                linkTo(methodOn(ExpedienteMedicoController.class).listarRegistrosPorMascota(id)).withRel("expedientes"),
                // Acción: POST /api/citas?mascotaId={id} (faltan veterinarioId, fechaHora y motivo).
                Link.of(linkTo(methodOn(CitaController.class).listarCitas()).toUriComponentsBuilder()
                        .queryParam("mascotaId", id).toUriString(), "agendar-cita"));

        if (mascota.getPropietario() != null && mascota.getPropietario().getId() != null) {
            Long propietarioId = mascota.getPropietario().getId();
            model.add(linkTo(methodOn(UsuarioController.class).obtenerUsuarioPorId(propietarioId))
                    .withRel("propietario"));
            model.add(linkTo(methodOn(MascotaController.class).listarMascotasPorPropietario(propietarioId))
                    .withRel("mascotas-propietario"));
        }
        return model;
    }
}
