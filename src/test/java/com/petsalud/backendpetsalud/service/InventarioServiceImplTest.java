package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.PedidoProveedor;
import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.repository.PedidoProveedorRepository;
import com.petsalud.backendpetsalud.repository.ProductoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Reposición automática de inventario: umbral 5 y reposición de 20 unidades.
 */
@ExtendWith(MockitoExtension.class)
class InventarioServiceImplTest {

    @Mock
    private PedidoProveedorRepository pedidoRepository;

    @Mock
    private ProductoRepository productoRepository;

    @InjectMocks
    private InventarioServiceImpl inventarioService;

    private Producto producto;

    @BeforeEach
    void configurar() {
        ReflectionTestUtils.setField(inventarioService, "umbralStock", 5);
        ReflectionTestUtils.setField(inventarioService, "cantidadReposicion", 20);

        producto = Producto.builder()
                .id(1L)
                .nombre("Antiparasitario")
                .precio(new BigDecimal("12990"))
                .stock(4)
                .build();
    }

    @Test
    void debeGenerarPedidoCuandoStockBajaDelUmbral() {
        when(pedidoRepository.existsByProductoIdAndEstado(1L, "Pendiente"))
                .thenReturn(false);

        when(pedidoRepository.save(any(PedidoProveedor.class)))
                .thenAnswer(i -> i.getArgument(0));

        Optional<PedidoProveedor> pedido =
                inventarioService.revisarStock(producto);

        assertTrue(pedido.isPresent());
        assertEquals(20, pedido.get().getCantidad());
        assertEquals(4, pedido.get().getStockAlGenerar());
        assertEquals("Pendiente", pedido.get().getEstado());
        assertSame(producto, pedido.get().getProducto());
    }

    @Test
    void noDebeGenerarPedidoSiStockSuficiente() {
        producto.setStock(5);

        assertTrue(inventarioService.revisarStock(producto).isEmpty());

        verify(pedidoRepository, never()).save(any());
    }

    @Test
    void noDebeDuplicarPedidoPendiente() {
        when(pedidoRepository.existsByProductoIdAndEstado(1L, "Pendiente"))
                .thenReturn(true);

        assertTrue(inventarioService.revisarStock(producto).isEmpty());

        verify(pedidoRepository, never()).save(any());
    }

    @Test
    void debeSumarStockAlRecibirPedido() {
        PedidoProveedor pedido = PedidoProveedor.builder()
                .id(7L)
                .producto(producto)
                .cantidad(20)
                .estado("Pendiente")
                .build();

        when(pedidoRepository.findById(7L))
                .thenReturn(Optional.of(pedido));

        when(pedidoRepository.save(any(PedidoProveedor.class)))
                .thenAnswer(i -> i.getArgument(0));

        PedidoProveedor resultado =
                inventarioService.recibirPedido(7L);

        assertEquals("Recibido", resultado.getEstado());
        assertNotNull(resultado.getFechaRecepcion());
        assertEquals(24, producto.getStock());
        verify(productoRepository).save(producto);
    }

    @Test
    void debeRechazarPedidoYaRecibido() {
        PedidoProveedor pedido = PedidoProveedor.builder()
                .id(7L)
                .producto(producto)
                .cantidad(20)
                .estado("Recibido")
                .build();

        when(pedidoRepository.findById(7L))
                .thenReturn(Optional.of(pedido));

        assertThrows(ConflictoException.class,
                () -> inventarioService.recibirPedido(7L));

        assertEquals(4, producto.getStock());
        verify(productoRepository, never()).save(any());
    }
}
