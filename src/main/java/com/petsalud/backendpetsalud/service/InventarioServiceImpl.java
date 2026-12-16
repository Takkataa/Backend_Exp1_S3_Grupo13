package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.PedidoProveedor;
import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.repository.PedidoProveedorRepository;
import com.petsalud.backendpetsalud.repository.ProductoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Lógica de reposición de inventario.
 *
 * El umbral y la cantidad a pedir se configuran en application.properties
 * (app.inventario.umbral-stock y app.inventario.cantidad-reposicion), para ajustarlos sin cambiar código.
 */
@Service
public class InventarioServiceImpl implements InventarioService {

    private static final Logger log = LoggerFactory.getLogger(InventarioServiceImpl.class);

    @Autowired
    private PedidoProveedorRepository pedidoRepository;

    @Autowired
    private ProductoRepository productoRepository;

    // Stock mínimo: bajo este valor se genera el pedido.
    @Value("${app.inventario.umbral-stock:5}")
    private int umbralStock;

    // Unidades que se piden al proveedor en cada reposición.
    @Value("${app.inventario.cantidad-reposicion:20}")
    private int cantidadReposicion;

    @Override
    public Optional<PedidoProveedor> revisarStock(Producto producto) {
        if (producto == null || producto.getId() == null || producto.getStock() == null) {
            return Optional.empty();
        }
        if (producto.getStock() >= umbralStock
                || pedidoRepository.existsByProductoIdAndEstado(producto.getId(), PedidoProveedor.PENDIENTE)) {
            return Optional.empty();
        }
        PedidoProveedor pedido = PedidoProveedor.builder()
                .producto(producto)
                .cantidad(cantidadReposicion)
                .stockAlGenerar(producto.getStock())
                .fechaSolicitud(LocalDateTime.now())
                .estado(PedidoProveedor.PENDIENTE)
                .build();
        log.info("INVENTARIO pedido_generado producto={} stock={} cantidad={}",
                producto.getId(), producto.getStock(), cantidadReposicion);
        return Optional.of(pedidoRepository.save(pedido));
    }

    @Override
    public List<PedidoProveedor> listarPedidos(String estado) {
        return estado == null || estado.isBlank()
                ? pedidoRepository.findAllByOrderByFechaSolicitudDesc()
                : pedidoRepository.findByEstadoOrderByFechaSolicitudDesc(estado);
    }

    @Override
    public Optional<PedidoProveedor> obtenerPedido(Long id) {
        return pedidoRepository.findById(id);
    }

    @Override
    @Transactional
    public PedidoProveedor recibirPedido(Long id) {
        PedidoProveedor pedido = pedidoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Pedido no encontrado"));
        if (!PedidoProveedor.PENDIENTE.equals(pedido.getEstado())) {
            throw new ConflictoException("El pedido ya fue recibido");
        }
        Producto producto = pedido.getProducto();
        int stockActual = producto.getStock() == null ? 0 : producto.getStock();
        producto.setStock(stockActual + pedido.getCantidad());
        productoRepository.save(producto);

        pedido.setEstado(PedidoProveedor.RECIBIDO);
        pedido.setFechaRecepcion(LocalDateTime.now());
        return pedidoRepository.save(pedido);
    }
}
