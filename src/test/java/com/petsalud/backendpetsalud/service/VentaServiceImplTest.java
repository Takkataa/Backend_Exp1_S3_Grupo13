
package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.*;
import com.petsalud.backendpetsalud.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VentaServiceImplTest {

    @Mock
    private VentaRepository ventaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private ProductoRepository productoRepository;

    @Mock
    private FidelizacionService fidelizacionService;

    @Mock
    private InventarioService inventarioService;

    @InjectMocks
    private VentaServiceImpl ventaService;

    private Usuario cliente;
    private Producto producto1;
    private Producto producto2;

    @BeforeEach
    void configurar() {
        cliente = Usuario.builder()
                .id(1L)
                .rol(Rol.CLIENTE)
                .build();

        producto1 = Producto.builder()
                .id(1L)
                .nombre("Alimento para perros")
                .precio(new BigDecimal("15000"))
                .stock(10)
                .build();

        producto2 = Producto.builder()
                .id(2L)
                .nombre("Collar")
                .precio(new BigDecimal("5000"))
                .stock(5)
                .build();
    }

    @Test
    void debeRealizarVentaCorrectamente() {
        when(usuarioRepository.findById(1L))
                .thenReturn(Optional.of(cliente));

        when(productoRepository.findAllById(List.of(1L, 2L)))
                .thenReturn(List.of(producto1, producto2));

        when(ventaRepository.save(any(Venta.class)))
                .thenAnswer(i -> i.getArgument(0));

        Venta resultado =
                ventaService.realizarVenta(
                        1L, List.of(1L, 2L));

        assertNotNull(resultado);
        assertNotNull(resultado.getFecha());
        assertSame(cliente, resultado.getUsuario());
        assertEquals(2, resultado.getProductos().size());

        assertSame(producto1,
                resultado.getProductos().get(0));

        assertSame(producto2,
                resultado.getProductos().get(1));

        assertEquals(0, new BigDecimal("20000")
                .compareTo(resultado.getTotal()));

        verify(ventaRepository).save(any(Venta.class));
    }

    @Test
    void debeDescontarStockCorrectamente() {
        when(usuarioRepository.findById(1L))
                .thenReturn(Optional.of(cliente));

        when(productoRepository.findAllById(List.of(1L, 2L)))
                .thenReturn(List.of(producto1, producto2));

        ventaService.realizarVenta(1L, List.of(1L, 2L));

        assertEquals(9, producto1.getStock());
        assertEquals(4, producto2.getStock());

        verify(productoRepository).save(producto1);
        verify(productoRepository).save(producto2);
    }

    @Test
    void debeOtorgarPuntosYRevisarStockAlVender() {
        when(usuarioRepository.findById(1L))
                .thenReturn(Optional.of(cliente));

        when(productoRepository.findAllById(List.of(1L, 2L)))
                .thenReturn(List.of(producto1, producto2));

        when(ventaRepository.save(any(Venta.class)))
                .thenAnswer(i -> i.getArgument(0));

        Venta resultado =
                ventaService.realizarVenta(
                        1L, List.of(1L, 2L));

        verify(fidelizacionService).otorgarPuntosPorCompra(resultado);
        verify(inventarioService).revisarStock(producto1);
        verify(inventarioService).revisarStock(producto2);
    }

    @Test
    void debeVenderVariasUnidadesDelMismoProducto() {
        when(usuarioRepository.findById(1L))
                .thenReturn(Optional.of(cliente));

        when(productoRepository.findAllById(List.of(2L)))
                .thenReturn(List.of(producto2));

        when(ventaRepository.save(any(Venta.class)))
                .thenAnswer(i -> i.getArgument(0));

        Venta resultado =
                ventaService.realizarVenta(
                        1L, List.of(2L, 2L));

        // Dos unidades de 5000: el stock baja de 5 a 3 y la venta registra ambas unidades.
        assertEquals(3, producto2.getStock());
        assertEquals(0, new BigDecimal("10000")
                .compareTo(resultado.getTotal()));
        assertEquals(2, resultado.getProductos().size());

        verify(productoRepository, times(1)).save(producto2);
    }

    @Test
    void debeRechazarSiNoHayUnidadesSuficientes() {
        producto2.setStock(1);

        when(usuarioRepository.findById(1L))
                .thenReturn(Optional.of(cliente));

        when(productoRepository.findAllById(List.of(2L)))
                .thenReturn(List.of(producto2));

        assertThrows(IllegalArgumentException.class,
                () -> ventaService.realizarVenta(
                        1L, List.of(2L, 2L)));

        // La venta no se registra y el stock queda intacto.
        assertEquals(1, producto2.getStock());
        verify(ventaRepository, never()).save(any());
        verify(productoRepository, never()).save(any());
    }

    @Test
    void debeRechazarProductoSinStock() {
        producto1.setStock(0);

        when(usuarioRepository.findById(1L))
                .thenReturn(Optional.of(cliente));

        when(productoRepository.findAllById(List.of(1L)))
                .thenReturn(List.of(producto1));

        assertThrows(IllegalArgumentException.class,
                () -> ventaService.realizarVenta(
                        1L, List.of(1L)));

        assertEquals(0, producto1.getStock());

        verify(ventaRepository, never()).save(any());
        verify(productoRepository, never()).save(any());
    }

    @Test
    void debeRechazarProductoInexistente() {
        when(usuarioRepository.findById(1L))
                .thenReturn(Optional.of(cliente));

        when(productoRepository.findAllById(List.of(99L)))
                .thenReturn(List.of());

        assertThrows(IllegalArgumentException.class,
                () -> ventaService.realizarVenta(
                        1L, List.of(99L)));

        verify(ventaRepository, never()).save(any());
    }

    @Test
    void debeRechazarUsuarioInexistente() {
        when(usuarioRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> ventaService.realizarVenta(
                        99L, List.of(1L)));

        verify(ventaRepository, never()).save(any());
    }

    @Test
    void debeListarVentasPorUsuario() {
        Venta venta = Venta.builder()
                .id(1L)
                .usuario(cliente)
                .total(new BigDecimal("15000"))
                .build();

        when(ventaRepository.findByUsuarioId(1L))
                .thenReturn(List.of(venta));

        List<Venta> resultado =
                ventaService.listarVentasPorUsuario(1L);

        assertEquals(1, resultado.size());
        assertSame(cliente, resultado.get(0).getUsuario());
    }
}
