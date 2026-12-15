package com.petsalud.backendpetsalud.repository;

import com.petsalud.backendpetsalud.entity.PedidoProveedor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Acceso a datos de los pedidos de reposición a proveedor.
 */
@Repository
public interface PedidoProveedorRepository extends JpaRepository<PedidoProveedor, Long> {

    /**
     * true si el producto ya tiene un pedido en el estado indicado (evita pedir dos veces lo mismo).
     */
    boolean existsByProductoIdAndEstado(Long productoId, String estado);

    /**
     * Pedidos en un estado, del más reciente al más antiguo.
     */
    List<PedidoProveedor> findByEstadoOrderByFechaSolicitudDesc(String estado);

    /**
     * Todos los pedidos, del más reciente al más antiguo.
     */
    List<PedidoProveedor> findAllByOrderByFechaSolicitudDesc();

    /**
     * Pedidos de un producto.
     */
    List<PedidoProveedor> findByProductoId(Long productoId);
}
