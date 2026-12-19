package com.petsalud.backendpetsalud.documentacion;

import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.entity.Notificacion;
import com.petsalud.backendpetsalud.entity.Recompensa;
import com.petsalud.backendpetsalud.entity.Venta;
import com.petsalud.backendpetsalud.repository.CitaRepository;
import com.petsalud.backendpetsalud.repository.ExpedienteMedicoRepository;
import com.petsalud.backendpetsalud.repository.NotificacionRepository;
import com.petsalud.backendpetsalud.repository.RecompensaRepository;
import com.petsalud.backendpetsalud.repository.VentaRepository;
import com.petsalud.backendpetsalud.support.SeguridadTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.hateoas.MediaTypes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifica que las respuestas de las entidades del caso incluyan enlaces HATEOAS (formato HAL)
 * y que esos enlaces apunten a las rutas correctas de los recursos relacionados.
 */
class HateoasEnlacesTest extends SeguridadTestBase {

    @Autowired private CitaRepository citaRepository;
    @Autowired private ExpedienteMedicoRepository expedienteRepository;
    @Autowired private VentaRepository ventaRepository;
    @Autowired private RecompensaRepository recompensaRepository;
    @Autowired private NotificacionRepository notificacionRepository;

    private Cita cita;
    private ExpedienteMedico expediente;
    private Venta venta;
    private Recompensa recompensa;
    private Notificacion notificacion;

    @BeforeEach
    void crearRegistrosRelacionados() {
        cita = citaRepository.save(Cita.builder()
                .fechaHora(LocalDateTime.of(2026, 12, 15, 10, 30))
                .estado("Agendada").motivo("Vacuna antirrábica")
                .mascota(mascotaCliente).veterinario(veterinario)
                .build());

        expediente = expedienteRepository.save(ExpedienteMedico.builder()
                .fecha(LocalDateTime.now())
                .descripcion("Control anual").diagnostico("Sano").tratamiento("Ninguno")
                .mascota(mascotaCliente).veterinario(veterinario)
                .build());

        venta = ventaRepository.save(Venta.builder()
                .fecha(LocalDateTime.now())
                .total(new BigDecimal("15990"))
                .usuario(cliente)
                .productos(new ArrayList<>(List.of(producto)))
                .build());

        recompensa = recompensaRepository.save(Recompensa.builder()
                .puntos(150).descripcion("Compra superior a $15.000")
                .fecha(LocalDateTime.now())
                .usuario(cliente)
                .build());

        notificacion = notificacionRepository.save(Notificacion.builder()
                .mensaje("Recordatorio: Luna tiene una cita mañana a las 10:00")
                .tipo("Recordatorio").fecha(LocalDateTime.now()).leida(false)
                .usuario(cliente)
                .build());
    }

    // ---------- Cita ----------

    @Test
    @DisplayName("Cita: enlaces a sí misma, a su mascota, a los expedientes y a las acciones disponibles")
    void cita_incluyeEnlacesRelacionados() throws Exception {
        Long mascotaId = mascotaCliente.getId();
        get("/api/citas/" + cita.getId(), tokenVeterinario)
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaTypes.HAL_JSON))
                .andExpect(jsonPath("$.motivo").value("Vacuna antirrábica"))
                .andExpect(jsonPath("$._links.self.href", endsWith("/api/citas/" + cita.getId())))
                .andExpect(jsonPath("$._links.mascota.href", endsWith("/api/mascotas/" + mascotaId)))
                .andExpect(jsonPath("$._links.expedientes.href", endsWith("/api/expedientes/mascota/" + mascotaId)))
                .andExpect(jsonPath("$._links['citas-mascota'].href", endsWith("/api/citas/mascota/" + mascotaId)))
                .andExpect(jsonPath("$._links['agenda-veterinario'].href",
                        endsWith("/api/citas/veterinario/" + veterinario.getId())))
                .andExpect(jsonPath("$._links['actualizar-estado'].href",
                        containsString("/api/citas/" + cita.getId() + "/estado")))
                .andExpect(jsonPath("$._links.cancelar.href", endsWith("/api/citas/" + cita.getId())));
    }

    @Test
    @DisplayName("GET /api/citas: colección HAL con _embedded.citas y enlace self")
    void citas_coleccionHal() throws Exception {
        get("/api/citas", tokenVeterinario)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.citas[0].id").value(cita.getId()))
                .andExpect(jsonPath("$._embedded.citas[0]._links.self.href", endsWith("/api/citas/" + cita.getId())))
                .andExpect(jsonPath("$._links.self.href", endsWith("/api/citas")))
                .andExpect(jsonPath("$._links['crear-cita'].href", endsWith("/api/citas")));
    }

    @Test
    @DisplayName("POST /api/citas: responde 201 Created con la cabecera Location y los enlaces de la nueva cita")
    void cita_creadaDevuelve201ConLocation() throws Exception {
        post("/api/citas?mascotaId=" + mascotaCliente.getId() + "&veterinarioId=" + veterinario.getId()
                + "&fechaHora=2026-12-20T09:00:00&motivo=Control", tokenVeterinario)
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, containsString("/api/citas/")))
                .andExpect(jsonPath("$.estado").value("Agendada"))
                .andExpect(jsonPath("$._links.self.href").exists())
                .andExpect(jsonPath("$._links.mascota.href").exists());
    }

    @Test
    @DisplayName("POST /api/citas con una mascota inexistente: 400 con detalle del error (no 500)")
    void cita_mascotaInexistenteDevuelve400() throws Exception {
        post("/api/citas?mascotaId=999999&veterinarioId=" + veterinario.getId()
                + "&fechaHora=2026-12-20T09:00:00&motivo=Control", tokenVeterinario)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Mascota no encontrada"));
    }

    @Test
    @DisplayName("POST /api/citas con una fecha mal escrita: 400 que explica el formato esperado")
    void cita_fechaInvalidaDevuelve400() throws Exception {
        post("/api/citas?mascotaId=" + mascotaCliente.getId() + "&veterinarioId=" + veterinario.getId()
                + "&fechaHora=15-12-2026&motivo=Control", tokenVeterinario)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Fecha inválida"))
                .andExpect(jsonPath("$.detail", containsString("ISO 8601")));
    }

    // ---------- Mascota ----------

    @Test
    @DisplayName("Mascota: enlaces a propietario, citas, expedientes y a la acción agendar-cita; sin listas anidadas")
    void mascota_incluyeEnlacesRelacionados() throws Exception {
        Long id = mascotaCliente.getId();
        get("/api/mascotas/" + id, tokenCliente)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Firulais"))
                .andExpect(jsonPath("$.citas").doesNotExist()) // se navega con enlaces, no con listas anidadas
                .andExpect(jsonPath("$._links.self.href", endsWith("/api/mascotas/" + id)))
                .andExpect(jsonPath("$._links.propietario.href", endsWith("/api/usuarios/" + cliente.getId())))
                .andExpect(jsonPath("$._links.citas.href", endsWith("/api/citas/mascota/" + id)))
                .andExpect(jsonPath("$._links.expedientes.href", endsWith("/api/expedientes/mascota/" + id)))
                .andExpect(jsonPath("$._links['agendar-cita'].href", containsString("mascotaId=" + id)));
    }

    // ---------- Expediente médico ----------

    @Test
    @DisplayName("Expediente: enlaces a la mascota, a su historial y a sus citas")
    void expediente_incluyeEnlacesRelacionados() throws Exception {
        Long mascotaId = mascotaCliente.getId();
        get("/api/expedientes/" + expediente.getId(), tokenVeterinario)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.diagnostico").value("Sano"))
                .andExpect(jsonPath("$._links.self.href", endsWith("/api/expedientes/" + expediente.getId())))
                .andExpect(jsonPath("$._links.mascota.href", endsWith("/api/mascotas/" + mascotaId)))
                .andExpect(jsonPath("$._links['historial-mascota'].href",
                        endsWith("/api/expedientes/mascota/" + mascotaId)))
                .andExpect(jsonPath("$._links['citas-mascota'].href", endsWith("/api/citas/mascota/" + mascotaId)));
    }

    @Test
    @DisplayName("GET /api/expedientes: colección HAL con _embedded.expedientes")
    void expedientes_coleccionHal() throws Exception {
        get("/api/expedientes", tokenVeterinario)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.expedientes[0]._links.mascota.href").exists())
                .andExpect(jsonPath("$._links.self.href", endsWith("/api/expedientes")))
                .andExpect(jsonPath("$._links['crear-expediente'].href", endsWith("/api/expedientes")));
    }

    // ---------- Producto ----------

    @Test
    @DisplayName("Producto: enlaces al catálogo y a los productos de la misma categoría")
    void producto_incluyeEnlacesRelacionados() throws Exception {
        get("/api/productos/" + producto.getId(), tokenCliente)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.self.href", endsWith("/api/productos/" + producto.getId())))
                .andExpect(jsonPath("$._links.productos.href", endsWith("/api/productos")))
                .andExpect(jsonPath("$._links['actualizar-producto'].href", endsWith("/api/productos/" + producto.getId())))
                .andExpect(jsonPath("$._links['misma-categoria'].href", containsString("categoria=Alimentos")));
    }

    // ---------- Venta ----------

    @Test
    @DisplayName("Venta: enlaces al cliente, a sus compras y recompensas, y al producto vendido")
    void venta_incluyeEnlacesRelacionados() throws Exception {
        get("/api/ventas/" + venta.getId(), tokenVeterinario)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.self.href", endsWith("/api/ventas/" + venta.getId())))
                .andExpect(jsonPath("$._links.cliente.href", endsWith("/api/usuarios/" + cliente.getId())))
                .andExpect(jsonPath("$._links['ventas-cliente'].href", endsWith("/api/ventas/usuario/" + cliente.getId())))
                .andExpect(jsonPath("$._links['recompensas-cliente'].href",
                        endsWith("/api/recompensas/usuario/" + cliente.getId())))
                .andExpect(jsonPath("$._links.productos.href", endsWith("/api/productos/" + producto.getId())));
    }

    @Test
    @DisplayName("GET /api/ventas (ADMIN): colección HAL con _embedded.ventas")
    void ventas_coleccionHal() throws Exception {
        get("/api/ventas", tokenAdmin)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.ventas[0]._links.self.href").exists())
                .andExpect(jsonPath("$._links.self.href", endsWith("/api/ventas")));
    }

    // ---------- Recompensa ----------

    @Test
    @DisplayName("Recompensa: enlaces al usuario, a sus puntos y a sus compras")
    void recompensa_incluyeEnlacesRelacionados() throws Exception {
        get("/api/recompensas/" + recompensa.getId(), tokenVeterinario)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.puntos").value(150))
                .andExpect(jsonPath("$._links.self.href", endsWith("/api/recompensas/" + recompensa.getId())))
                .andExpect(jsonPath("$._links.usuario.href", endsWith("/api/usuarios/" + cliente.getId())))
                .andExpect(jsonPath("$._links['recompensas-usuario'].href",
                        endsWith("/api/recompensas/usuario/" + cliente.getId())))
                .andExpect(jsonPath("$._links['compras-usuario'].href", endsWith("/api/ventas/usuario/" + cliente.getId())));
    }

    // ---------- Notificación (retroalimentación de la Sumativa 3) ----------

    @Test
    @DisplayName("Notificación: enlaces a la bandeja, a las no leídas, al usuario y a la acción marcar-leida")
    void notificacion_incluyeEnlacesRelacionados() throws Exception {
        Long clienteId = cliente.getId();
        get("/api/notificaciones/" + notificacion.getId(), tokenCliente)
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaTypes.HAL_JSON))
                .andExpect(jsonPath("$.leida").value(false))
                .andExpect(jsonPath("$._links.self.href", endsWith("/api/notificaciones/" + notificacion.getId())))
                .andExpect(jsonPath("$._links.notificaciones.href", endsWith("/api/notificaciones/usuario/" + clienteId)))
                .andExpect(jsonPath("$._links['no-leidas'].href",
                        endsWith("/api/notificaciones/usuario/" + clienteId + "/no-leidas")))
                .andExpect(jsonPath("$._links.usuario.href", endsWith("/api/usuarios/" + clienteId)))
                .andExpect(jsonPath("$._links['marcar-leida'].href",
                        endsWith("/api/notificaciones/" + notificacion.getId() + "/leida")));
    }

    @Test
    @DisplayName("Notificación leída: el enlace marcar-leida desaparece de la respuesta")
    void notificacion_leidaYaNoOfreceMarcarLeida() throws Exception {
        put("/api/notificaciones/" + notificacion.getId() + "/leida", tokenCliente)
                .andExpect(status().isNoContent());

        get("/api/notificaciones/" + notificacion.getId(), tokenCliente)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leida").value(true))
                .andExpect(jsonPath("$._links['marcar-leida']").doesNotExist())
                .andExpect(jsonPath("$._links.notificaciones.href").exists());
    }

    @Test
    @DisplayName("GET /api/notificaciones/usuario/{id}: colección HAL con _embedded.notificaciones")
    void notificaciones_coleccionHal() throws Exception {
        Long clienteId = cliente.getId();
        get("/api/notificaciones/usuario/" + clienteId, tokenCliente)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.notificaciones[0].id").value(notificacion.getId()))
                .andExpect(jsonPath("$._embedded.notificaciones[0]._links['marcar-leida'].href").exists())
                .andExpect(jsonPath("$._links.self.href", endsWith("/api/notificaciones/usuario/" + clienteId)))
                .andExpect(jsonPath("$._links['no-leidas'].href",
                        endsWith("/api/notificaciones/usuario/" + clienteId + "/no-leidas")));
    }

    // ---------- Usuario (retroalimentación de la Sumativa 3) ----------

    @Test
    @DisplayName("Usuario CLIENTE: enlaces a sus mascotas, compras, recompensas y notificaciones")
    void usuarioCliente_incluyeEnlacesSegunRol() throws Exception {
        Long clienteId = cliente.getId();
        get("/api/usuarios/" + clienteId, tokenCliente)
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaTypes.HAL_JSON))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$._links.self.href", endsWith("/api/usuarios/" + clienteId)))
                .andExpect(jsonPath("$._links.actualizar.href", endsWith("/api/usuarios/" + clienteId)))
                .andExpect(jsonPath("$._links.mascotas.href", endsWith("/api/mascotas/propietario/" + clienteId)))
                .andExpect(jsonPath("$._links.compras.href", endsWith("/api/ventas/usuario/" + clienteId)))
                .andExpect(jsonPath("$._links.recompensas.href", endsWith("/api/recompensas/usuario/" + clienteId)))
                .andExpect(jsonPath("$._links.notificaciones.href", endsWith("/api/notificaciones/usuario/" + clienteId)))
                .andExpect(jsonPath("$._links.agenda").doesNotExist());
    }

    @Test
    @DisplayName("Usuario VETERINARIO: enlace a su agenda de citas, sin enlaces de cliente")
    void usuarioVeterinario_incluyeAgenda() throws Exception {
        Long vetId = veterinario.getId();
        get("/api/usuarios/" + vetId, tokenAdmin)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.agenda.href", endsWith("/api/citas/veterinario/" + vetId)))
                .andExpect(jsonPath("$._links.mascotas").doesNotExist())
                .andExpect(jsonPath("$._links.compras").doesNotExist());
    }

    @Test
    @DisplayName("GET /api/usuarios (ADMIN): colección HAL con _embedded.usuarios y enlace self")
    void usuarios_coleccionHal() throws Exception {
        get("/api/usuarios", tokenAdmin)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.usuarios[0]._links.self.href").exists())
                .andExpect(jsonPath("$._links.self.href", endsWith("/api/usuarios")));
    }

    // ---------- Seguridad intacta ----------

    @Test
    @DisplayName("Los enlaces no saltan la seguridad: un cliente ajeno sigue recibiendo 403 en la mascota")
    void enlaces_noSaltanLaSeguridad() throws Exception {
        get("/api/mascotas/" + mascotaCliente.getId(), tokenOtroCliente).andExpect(status().isForbidden());
        get("/api/citas", tokenCliente).andExpect(status().isForbidden());
    }
}
