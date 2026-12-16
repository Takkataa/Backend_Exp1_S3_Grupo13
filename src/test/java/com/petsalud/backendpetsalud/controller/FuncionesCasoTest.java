package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.PedidoProveedor;
import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.entity.Recompensa;
import com.petsalud.backendpetsalud.repository.CitaRepository;
import com.petsalud.backendpetsalud.repository.NotificacionRepository;
import com.petsalud.backendpetsalud.repository.PedidoProveedorRepository;
import com.petsalud.backendpetsalud.repository.RecompensaRepository;
import com.petsalud.backendpetsalud.support.SeguridadTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Funciones que pide el caso PetSalud en el EFT, probadas a través de la API completa:
 * puntos automáticos por compra, pedidos a proveedor por stock bajo, reporte de más vendidos y
 * recordatorios automáticos de citas. Umbral de stock por defecto: 5; reposición: 20 unidades; 1 punto por $100.
 */
class FuncionesCasoTest extends SeguridadTestBase {

    @Autowired private RecompensaRepository recompensaRepository;
    @Autowired private PedidoProveedorRepository pedidoRepository;
    @Autowired private CitaRepository citaRepository;
    @Autowired private NotificacionRepository notificacionRepository;

    private Producto collar;

    @BeforeEach
    void crearProductoConPocoStock() {
        collar = productoRepository.save(Producto.builder()
                .nombre("Collar reflectante").descripcion("Talla M")
                .precio(new BigDecimal("4990")).stock(5).categoria("Accesorios")
                .build());
    }

    private void vender(Long... productos) throws Exception {
        StringBuilder ids = new StringBuilder("[");
        for (int i = 0; i < productos.length; i++) {
            ids.append(i == 0 ? "" : ",").append(productos[i]);
        }
        post("/api/ventas?usuarioId=" + cliente.getId(), tokenCliente, ids.append("]").toString())
                .andExpect(status().isCreated());
    }

    // ---------- Puntos automáticos ----------

    @Test
    @DisplayName("Cada compra suma puntos automáticamente: 1 punto por cada $100")
    void compra_otorgaPuntos() throws Exception {
        vender(producto.getId(), collar.getId()); // 15.990 + 4.990 = 20.980

        List<Recompensa> recompensas = recompensaRepository.findByUsuarioId(cliente.getId());
        assertThat(recompensas).hasSize(1);
        assertThat(recompensas.get(0).getPuntos()).isEqualTo(209);
    }

    // ---------- Pedidos a proveedor ----------

    @Test
    @DisplayName("Cuando el stock baja del umbral se genera un pedido a proveedor, sin duplicarlo")
    void stockBajo_generaPedidoUnaVez() throws Exception {
        vender(collar.getId()); // 5 -> 4: bajo el umbral
        vender(collar.getId()); // 4 -> 3: ya hay un pedido pendiente

        List<PedidoProveedor> pedidos = pedidoRepository.findByProductoId(collar.getId());
        assertThat(pedidos).hasSize(1);
        assertThat(pedidos.get(0).getEstado()).isEqualTo("Pendiente");
        assertThat(pedidos.get(0).getStockAlGenerar()).isEqualTo(4);

        // El producto con stock suficiente no genera pedido.
        assertThat(pedidoRepository.findByProductoId(producto.getId())).isEmpty();
    }

    @Test
    @DisplayName("Recibir el pedido suma el stock y quita el enlace recibir; recibirlo otra vez responde 409")
    void recibirPedido_sumaStock() throws Exception {
        vender(collar.getId());
        Long pedidoId = pedidoRepository.findByProductoId(collar.getId()).get(0).getId();

        get("/api/pedidos-proveedor/" + pedidoId, tokenAdmin)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.recibir.href").exists())
                .andExpect(jsonPath("$._links.producto.href").exists());

        put("/api/pedidos-proveedor/" + pedidoId + "/recibir", tokenAdmin)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("Recibido"))
                .andExpect(jsonPath("$._links.recibir").doesNotExist());

        assertThat(productoRepository.findById(collar.getId()).orElseThrow().getStock()).isEqualTo(24);

        put("/api/pedidos-proveedor/" + pedidoId + "/recibir", tokenAdmin)
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Solo ADMIN consulta los pedidos a proveedor")
    void pedidos_soloAdmin() throws Exception {
        vender(collar.getId());

        get("/api/pedidos-proveedor?estado=Pendiente", tokenAdmin)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.pedidos[0].cantidad").value(20));
        get("/api/pedidos-proveedor", tokenVeterinario).andExpect(status().isForbidden());
        get("/api/pedidos-proveedor", tokenCliente).andExpect(status().isForbidden());
    }

    // ---------- Reporte de más vendidos ----------

    @Test
    @DisplayName("El reporte ordena los productos por unidades vendidas y enlaza a cada producto")
    void reporte_masVendidos() throws Exception {
        vender(producto.getId(), collar.getId());
        vender(collar.getId());

        get("/api/reportes/productos-mas-vendidos", tokenAdmin)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.productos[0].nombre").value("Collar reflectante"))
                .andExpect(jsonPath("$._embedded.productos[0].unidadesVendidas").value(2))
                .andExpect(jsonPath("$._embedded.productos[0]._links.producto.href").exists())
                .andExpect(jsonPath("$._embedded.productos[1].unidadesVendidas").value(1));

        get("/api/reportes/productos-mas-vendidos", tokenCliente).andExpect(status().isForbidden());
        get("/api/reportes/productos-mas-vendidos?top=0", tokenAdmin).andExpect(status().isBadRequest());
    }

    // ---------- Recordatorios ----------

    @Test
    @DisplayName("Los recordatorios llegan al dueño de cada cita Agendada y no se repiten")
    void recordatorios_citasDeManana() throws Exception {
        LocalDate manana = LocalDate.now().plusDays(1);
        citaRepository.save(Cita.builder()
                .fechaHora(manana.atTime(10, 30)).estado("Agendada").motivo("Vacuna antirrábica")
                .mascota(mascotaCliente).veterinario(veterinario).build());
        citaRepository.save(Cita.builder()
                .fechaHora(manana.atTime(12, 0)).estado("Cancelada").motivo("Control")
                .mascota(mascotaCliente).veterinario(veterinario).build());

        post("/api/recordatorios/enviar?fecha=" + manana, tokenAdmin)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enviados").value(1));

        assertThat(notificacionRepository.findByUsuarioId(cliente.getId()))
                .hasSize(1)
                .allSatisfy(n -> assertThat(n.getTipo()).isEqualTo("Recordatorio"));

        // Segundo envío del mismo día: no se repite.
        post("/api/recordatorios/enviar?fecha=" + manana, tokenAdmin)
                .andExpect(jsonPath("$.enviados").value(0));

        post("/api/recordatorios/enviar", tokenCliente).andExpect(status().isForbidden());
    }
}
