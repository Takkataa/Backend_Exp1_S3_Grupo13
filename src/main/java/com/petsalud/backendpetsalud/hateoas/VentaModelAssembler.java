package com.petsalud.backendpetsalud.hateoas;

import com.petsalud.backendpetsalud.controller.ProductoController;
import com.petsalud.backendpetsalud.controller.RecompensaController;
import com.petsalud.backendpetsalud.controller.UsuarioController;
import com.petsalud.backendpetsalud.controller.VentaController;
import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.entity.Venta;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * Convierte una Venta en un EntityModel con enlaces HATEOAS.
 *
 * Enlaces: self, ventas-cliente, cliente, recompensas-cliente y un enlace "productos"
 * por cada producto vendido (en HAL se muestran como una lista bajo la misma relación).
 */
@Component
public class VentaModelAssembler implements RepresentationModelAssembler<Venta, EntityModel<Venta>> {

    @Override
    public EntityModel<Venta> toModel(Venta venta) {
        EntityModel<Venta> model = EntityModel.of(venta,
                linkTo(methodOn(VentaController.class).obtenerVentaPorId(venta.getId())).withSelfRel());

        if (venta.getUsuario() != null && venta.getUsuario().getId() != null) {
            Long usuarioId = venta.getUsuario().getId();
            model.add(linkTo(methodOn(VentaController.class).listarVentasPorUsuario(usuarioId)).withRel("ventas-cliente"));
            model.add(linkTo(methodOn(UsuarioController.class).obtenerUsuarioPorId(usuarioId)).withRel("cliente"));
            model.add(linkTo(methodOn(RecompensaController.class).listarRecompensasPorUsuario(usuarioId))
                    .withRel("recompensas-cliente"));
        }
        if (venta.getProductos() != null) {
            for (Producto producto : venta.getProductos()) {
                if (producto != null && producto.getId() != null) {
                    model.add(linkTo(methodOn(ProductoController.class).obtenerProductoPorId(producto.getId()))
                            .withRel("productos"));
                }
            }
        }
        return model;
    }
}
