package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Venta;
import com.petsalud.backendpetsalud.repository.ProductoRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import com.petsalud.backendpetsalud.repository.VentaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Lógica de negocio de ventas: valida productos y stock, descuenta inventario y calcula el total.
 *
 * Cada id de la lista recibida equivale a una unidad, por lo que [3, 3] vende dos unidades del producto 3.
 *
 * La venta es atómica: o se registra completa, o no cambia nada. El servicio valida el stock de todos los
 * productos antes de modificar el inventario y, además, @Transactional deshace cualquier cambio si algo
 * falla a mitad de camino.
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
        // El servicio comprueba primero que el comprador exista.
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        // Una venta sin productos, o con un id nulo, no tiene sentido y se rechaza con 400.
        if (productosIds == null || productosIds.isEmpty() || productosIds.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("La venta debe incluir al menos un producto válido");
        }

        // Cada id de la lista representa una unidad: [3, 3] equivale a dos unidades del producto 3.
        // El conteo conserva el orden de llegada para que la venta liste los productos tal como se pidieron.
        Map<Long, Long> unidadesPorProducto = productosIds.stream()
                .collect(Collectors.groupingBy(Function.identity(), LinkedHashMap::new, Collectors.counting()));

        // La base de datos se consulta una sola vez por producto distinto. Si alguno no existe, la venta se rechaza.
        List<Long> idsDistintos = List.copyOf(unidadesPorProducto.keySet());
        Map<Long, Producto> productosPorId = productoRepository.findAllById(idsDistintos).stream()
                .collect(Collectors.toMap(Producto::getId, Function.identity()));

        if (productosPorId.size() != idsDistintos.size()) {
            throw new IllegalArgumentException("Algunos productos no fueron encontrados");
        }

        // 1) Antes de modificar el inventario, el servicio verifica que cada producto tenga stock
        //    suficiente para todas las unidades pedidas.
        for (Map.Entry<Long, Long> pedido : unidadesPorProducto.entrySet()) {
            Producto producto = productosPorId.get(pedido.getKey());
            int disponible = producto.getStock() == null ? 0 : producto.getStock();
            if (disponible <= 0) {
                throw new IllegalArgumentException("El producto " + producto.getNombre() + " no tiene stock disponible");
            }
            if (disponible < pedido.getValue()) {
                throw new IllegalArgumentException("El producto " + producto.getNombre() + " no tiene stock suficiente"
                        + " (disponible: " + disponible + ", solicitado: " + pedido.getValue() + ")");
            }
        }

        // 2) Con todo validado, descuenta las unidades vendidas de cada producto y revisa si el stock
        //    quedó bajo el umbral, en cuyo caso InventarioService genera el pedido a proveedor.
        for (Map.Entry<Long, Long> pedido : unidadesPorProducto.entrySet()) {
            Producto producto = productosPorId.get(pedido.getKey());
            producto.setStock(producto.getStock() - pedido.getValue().intValue());
            productoRepository.save(producto);
            inventarioService.revisarStock(producto);
        }

        // La venta guarda una fila por unidad, de modo que el total y el reporte de más vendidos
        // cuentan correctamente las unidades repetidas. BigDecimal evita errores de redondeo en dinero.
        List<Producto> productosVendidos = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (Long id : productosIds) {
            Producto producto = productosPorId.get(id);
            productosVendidos.add(producto);
            total = total.add(producto.getPrecio());
        }

        // La fecha la asigna el servidor, no el cliente.
        Venta venta = Venta.builder()
                .usuario(usuario)
                .productos(productosVendidos)
                .total(total)
                .fecha(LocalDateTime.now())
                .build();

        // Al guardar la venta se otorgan los puntos de fidelización dentro de la misma transacción.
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

