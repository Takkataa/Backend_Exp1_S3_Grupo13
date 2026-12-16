package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.PedidoProveedor;
import com.petsalud.backendpetsalud.entity.Producto;

import java.util.List;
import java.util.Optional;

/**
 * Reposición automática de inventario: pedidos a proveedor cuando el stock baja del umbral.
 */
public interface InventarioService {

    /**
     * Si el stock del producto quedó bajo el umbral y no hay un pedido pendiente para él, genera uno.
     *
     * @return el pedido generado, o vacío si no hacía falta
     */
    Optional<PedidoProveedor> revisarStock(Producto producto);

    /**
     * Pedidos a proveedor, del más reciente al más antiguo. Con estado null devuelve todos.
     */
    List<PedidoProveedor> listarPedidos(String estado);

    Optional<PedidoProveedor> obtenerPedido(Long id);

    /**
     * Registra la recepción del pedido: suma la cantidad al stock y lo marca como Recibido.
     *
     * @throws IllegalArgumentException si el pedido no existe (400)
     * @throws ConflictoException si el pedido ya fue recibido (409)
     */
    PedidoProveedor recibirPedido(Long id);
}
