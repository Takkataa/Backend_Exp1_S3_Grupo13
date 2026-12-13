package com.petsalud.backendpetsalud.hateoas;

import com.petsalud.backendpetsalud.controller.CitaController;
import com.petsalud.backendpetsalud.controller.ExpedienteMedicoController;
import com.petsalud.backendpetsalud.controller.MascotaController;
import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * Convierte un registro del expediente médico en un EntityModel con enlaces HATEOAS.
 *
 * Enlaces: self, expedientes (listado), mascota, historial-mascota y citas-mascota.
 */
@Component
public class ExpedienteMedicoModelAssembler
        implements RepresentationModelAssembler<ExpedienteMedico, EntityModel<ExpedienteMedico>> {

    @Override
    public EntityModel<ExpedienteMedico> toModel(ExpedienteMedico registro) {
        EntityModel<ExpedienteMedico> model = EntityModel.of(registro,
                linkTo(methodOn(ExpedienteMedicoController.class).obtenerRegistroPorId(registro.getId())).withSelfRel(),
                linkTo(methodOn(ExpedienteMedicoController.class).listarRegistros()).withRel("expedientes"));

        if (registro.getMascota() != null && registro.getMascota().getId() != null) {
            Long mascotaId = registro.getMascota().getId();
            model.add(linkTo(methodOn(MascotaController.class).obtenerMascotaPorId(mascotaId)).withRel("mascota"));
            model.add(linkTo(methodOn(ExpedienteMedicoController.class).listarRegistrosPorMascota(mascotaId))
                    .withRel("historial-mascota"));
            model.add(linkTo(methodOn(CitaController.class).listarCitasPorMascota(mascotaId))
                    .withRel("citas-mascota"));
        }
        return model;
    }
}
