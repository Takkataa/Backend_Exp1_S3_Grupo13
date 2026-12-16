package com.petsalud.backendpetsalud.hateoas;

import com.petsalud.backendpetsalud.controller.PedidoProveedorController;
import com.petsalud.backendpetsalud.controller.ProductoController;
import com.petsalud.backendpetsalud.entity.PedidoProveedor;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * Convierte un PedidoProveedor en un EntityModel con enlaces HATEOAS.
 *
 * Enlaces: self, pedidos, producto y, solo mientras está Pendiente, la acción recibir.
 */
@Component
public class PedidoProveedorModelAssembler
        implements RepresentationModelAssembler<PedidoProveedor, EntityModel<PedidoProveedor>> {

    @Override
    public EntityModel<PedidoProveedor> toModel(PedidoProveedor pedido) {
        EntityModel<PedidoProveedor> model = EntityModel.of(pedido,
                linkTo(methodOn(PedidoProveedorController.class).obtenerPedido(pedido.getId())).withSelfRel(),
                linkTo(methodOn(PedidoProveedorController.class).listarPedidos(null)).withRel("pedidos"));

        if (pedido.getProducto() != null && pedido.getProducto().getId() != null) {
            model.add(linkTo(methodOn(ProductoController.class).obtenerProductoPorId(pedido.getProducto().getId()))
                    .withRel("producto"));
        }
        // La acción recibir (PUT) solo se ofrece mientras el pedido está pendiente.
        if (PedidoProveedor.PENDIENTE.equals(pedido.getEstado())) {
            model.add(linkTo(methodOn(PedidoProveedorController.class).obtenerPedido(pedido.getId()))
                    .slash("recibir").withRel("recibir"));
        }
        return model;
    }
}
