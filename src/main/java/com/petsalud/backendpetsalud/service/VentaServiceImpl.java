package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Venta;
import com.petsalud.backendpetsalud.repository.ProductoRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import com.petsalud.backendpetsalud.repository.VentaRepository;
import com.petsalud.backendpetsalud.service.VentaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Lógica de negocio de ventas: valida productos y stock, descuenta inventario y calcula el total.
 *
 * La venta es atómica: o se registra completa, o no cambia nada. Antes, si el segundo producto no tenía
 * stock, el primero ya había quedado descontado. Ahora se valida todo antes de tocar el inventario y,
 * además, @Transactional deshace cualquier cambio si algo falla a mitad de camino.
 *
 * Al registrar la venta también se otorgan los puntos de fidelización (FidelizacionService) y se revisa
 * el stock de cada producto para generar pedidos a proveedor cuando baja del umbral (InventarioService).
 * Todo ocurre dentro de la misma transacción.
 */
@Service
public class VentaServiceImpl implements VentaService {

    // Repositorio de ventas.
    @Autowired
    private VentaRepository ventaRepository;

    // Repositorio de usuarios (comprador).
    @Autowired
    private UsuarioRepository usuarioRepository;

    // Repositorio de productos (stock y precios).
    @Autowired
    private ProductoRepository productoRepository;

    // Puntos automáticos por compra.
    @Autowired
    private FidelizacionService fidelizacionService;

    // Pedidos a proveedor cuando el stock baja del umbral.
    @Autowired
    private InventarioService inventarioService;

    @Override
    @Transactional
    public Venta realizarVenta(Long usuarioId, List<Long> productosIds) {
        // Se valida que el comprador exista.
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        // Se cargan los productos; si falta alguno se rechaza la venta.
        List<Producto> productos = productoRepository.findAllById(productosIds);

        if (productos.size() != productosIds.size()) {
            throw new IllegalArgumentException("Algunos productos no fueron encontrados");
        }

        // 1) Se valida el stock de TODOS los productos antes de descontar cualquiera.
        for (Producto producto : productos) {
            if (producto.getStock() == null || producto.getStock() <= 0) {
                throw new IllegalArgumentException("El producto " + producto.getNombre() + " no tiene stock disponible");
            }
        }

        // 2) Recién ahora se descuenta el inventario y se calcula el total.
        // Acumulador del total. Se usa BigDecimal para no perder precisión en dinero.
        BigDecimal total = BigDecimal.ZERO;
        for (Producto producto : productos) {
            // Se descuenta una unidad del inventario por cada producto vendido.
            producto.setStock(producto.getStock() - 1);
            productoRepository.save(producto);
            inventarioService.revisarStock(producto);

            total = total.add(producto.getPrecio());
        }

        // Se crea la venta con la fecha actual del servidor.
        Venta venta = Venta.builder()
                .usuario(usuario)
                .productos(productos)
                .total(total)
                .fecha(LocalDateTime.now())
                .build();

        Venta guardada = ventaRepository.save(venta);
        fidelizacionService.otorgarPuntosPorCompra(guardada);
        return guardada;
    }

    @Override
    public Optional<Venta> obtenerVentaPorId(Long id) {
        return ventaRepository.findById(id);
    }

    @Override
    public List<Venta> listarVentasPorUsuario(Long usuarioId) {
        return ventaRepository.findByUsuarioId(usuarioId);
    }

    @Override
    public List<Venta> listarTodasLasVentas() {
        return ventaRepository.findAll();
    }
}

