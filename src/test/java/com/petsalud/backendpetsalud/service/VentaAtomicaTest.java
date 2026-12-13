package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.ProductoRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import com.petsalud.backendpetsalud.repository.VentaRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Prueba de integración de la venta atómica (retroalimentación de la Sumativa 2).
 *
 * Escenario: se venden dos productos y el SEGUNDO no tiene stock. La venta debe rechazarse
 * y el PRIMERO debe conservar su stock original. Con el código anterior el primer producto
 * quedaba descontado aunque la venta fallara (rojo); ahora la venta es todo o nada (verde).
 *
 * A diferencia de las demás pruebas de integración, esta clase NO es @Transactional: así la base de datos
 * guarda (o deshace) los cambios de verdad, como en producción. Por eso limpia sus datos al terminar.
 * Usa las mismas anotaciones que SeguridadTestBase para reutilizar el mismo contexto de Spring.
 */
@SpringBootTest
@AutoConfigureMockMvc
class VentaAtomicaTest {

    @Autowired private VentaService ventaService;
    @Autowired private VentaRepository ventaRepository;
    @Autowired private ProductoRepository productoRepository;
    @Autowired private UsuarioRepository usuarioRepository;

    private Usuario comprador;
    private Producto conStock;
    private Producto sinStock;

    @BeforeEach
    void crearDatos() {
        comprador = usuarioRepository.save(Usuario.builder()
                .email("venta.atomica@test.cl").password("no-se-usa")
                .nombre("Vera").apellido("Prueba").rol(Rol.CLIENTE)
                .build());
        conStock = productoRepository.save(Producto.builder()
                .nombre("Collar").precio(new BigDecimal("4990")).stock(5).categoria("Accesorios")
                .build());
        sinStock = productoRepository.save(Producto.builder()
                .nombre("Antiparasitario").precio(new BigDecimal("12990")).stock(0).categoria("Medicamentos")
                .build());
    }

    @AfterEach
    void limpiarDatos() {
        ventaRepository.deleteAll(ventaRepository.findByUsuarioId(comprador.getId()));
        productoRepository.deleteAll(List.of(conStock, sinStock));
        usuarioRepository.delete(comprador);
    }

    @Test
    @DisplayName("Si el segundo producto no tiene stock, la venta se rechaza y el primero conserva su stock")
    void ventaFallida_noDescuentaNingunStock() {
        assertThatThrownBy(() -> ventaService.realizarVenta(
                comprador.getId(), List.of(conStock.getId(), sinStock.getId())))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Antiparasitario");

        // Se lee de nuevo desde la base de datos (no desde memoria).
        assertThat(productoRepository.findById(conStock.getId()).orElseThrow().getStock()).isEqualTo(5);
        assertThat(productoRepository.findById(sinStock.getId()).orElseThrow().getStock()).isZero();
        assertThat(ventaRepository.findByUsuarioId(comprador.getId())).isEmpty();
    }
}
