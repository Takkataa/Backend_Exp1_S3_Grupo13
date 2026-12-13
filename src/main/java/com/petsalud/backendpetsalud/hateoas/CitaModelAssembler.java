package com.petsalud.backendpetsalud.hateoas;

import com.petsalud.backendpetsalud.controller.CitaController;
import com.petsalud.backendpetsalud.controller.ExpedienteMedicoController;
import com.petsalud.backendpetsalud.controller.MascotaController;
import com.petsalud.backendpetsalud.entity.Cita;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * Convierte una Cita en un EntityModel con enlaces HATEOAS.
 *
 * Enlaces: self, citas (listado), mascota, expedientes y citas-mascota (historial de la mascota),
 * agenda-veterinario, y las acciones actualizar-estado y cancelar.
 * Las URLs se construyen con linkTo(methodOn(...)): si cambia una ruta en el controlador,
 * los enlaces se actualizan solos.
 */
@Component
public class CitaModelAssembler implements RepresentationModelAssembler<Cita, EntityModel<Cita>> {

    @Override
    public EntityModel<Cita> toModel(Cita cita) {
        EntityModel<Cita> model = EntityModel.of(cita,
                linkTo(methodOn(CitaController.class).obtenerCitaPorId(cita.getId())).withSelfRel(),
                linkTo(methodOn(CitaController.class).listarCitas()).withRel("citas"));

        if (cita.getMascota() != null && cita.getMascota().getId() != null) {
            Long mascotaId = cita.getMascota().getId();
            model.add(linkTo(methodOn(MascotaController.class).obtenerMascotaPorId(mascotaId)).withRel("mascota"));
            model.add(linkTo(methodOn(ExpedienteMedicoController.class).listarRegistrosPorMascota(mascotaId))
                    .withRel("expedientes"));
            model.add(linkTo(methodOn(CitaController.class).listarCitasPorMascota(mascotaId))
                    .withRel("citas-mascota"));
        }
        if (cita.getVeterinario() != null && cita.getVeterinario().getId() != null) {
            model.add(linkTo(methodOn(CitaController.class).listarCitasPorVeterinario(cita.getVeterinario().getId()))
                    .withRel("agenda-veterinario"));
        }

        // Acciones disponibles sobre la cita. actualizar-estado es PUT y requiere ?estado=Agendada|Completada|Cancelada.
        model.add(linkTo(methodOn(CitaController.class).obtenerCitaPorId(cita.getId())).slash("estado")
                .withRel("actualizar-estado"));
        model.add(linkTo(methodOn(CitaController.class).cancelarCita(cita.getId())).withRel("cancelar"));
        return model;
    }
}
