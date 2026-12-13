package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.repository.CitaRepository;
import com.petsalud.backendpetsalud.repository.ExpedienteMedicoRepository;
import com.petsalud.backendpetsalud.support.SeguridadTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Reglas de negocio agregadas según la retroalimentación de la Sumativa 2, probadas a través de la API completa
 * (seguridad + controlador + servicio + base H2).
 *
 * Cada prueba describe lo que el sistema DEBE hacer. Se escribieron primero (fallaban: rojo) y luego se
 * corrigió el código hasta que pasaron (verde).
 */
class ReglasNegocioTest extends SeguridadTestBase {

    private static final LocalDateTime HORARIO = LocalDateTime.of(2026, 12, 18, 9, 0);

    @Autowired
    private CitaRepository citaRepository;

    @Autowired
    private ExpedienteMedicoRepository expedienteRepository;

    private Cita cita;

    @BeforeEach
    void crearCita() {
        cita = citaRepository.save(Cita.builder()
                .fechaHora(HORARIO)
                .estado("Agendada").motivo("Control anual")
                .mascota(mascotaCliente).veterinario(veterinario)
                .build());
    }

    private String urlAgendar(LocalDateTime fechaHora) {
        return "/api/citas?mascotaId=" + mascotaCliente.getId() + "&veterinarioId=" + veterinario.getId()
                + "&fechaHora=" + fechaHora + "&motivo=Vacuna";
    }

    // ---------- Cancelar conserva la cita ----------

    @Test
    @DisplayName("Cancelar una cita la conserva con estado Cancelada y quita los enlaces de acción")
    void cancelar_conservaLaCita() throws Exception {
        delete("/api/citas/" + cita.getId(), tokenVeterinario)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("Cancelada"))
                .andExpect(jsonPath("$._links.cancelar").doesNotExist())
                .andExpect(jsonPath("$._links['actualizar-estado']").doesNotExist());

        // La cita sigue existiendo: el historial no se pierde.
        get("/api/citas/" + cita.getId(), tokenVeterinario)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("Cancelada"));
    }

    @Test
    @DisplayName("Cancelar dos veces la misma cita responde 409")
    void cancelar_dosVeces_409() throws Exception {
        delete("/api/citas/" + cita.getId(), tokenVeterinario).andExpect(status().isOk());
        delete("/api/citas/" + cita.getId(), tokenVeterinario)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Conflicto"));
    }

    // ---------- Estados válidos y transiciones ----------

    @Test
    @DisplayName("Un estado que no existe responde 400 con los valores permitidos")
    void estadoInvalido_400() throws Exception {
        put("/api/citas/" + cita.getId() + "/estado?estado=Terminada", tokenVeterinario)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("Agendada, Completada, Cancelada")));
    }

    @Test
    @DisplayName("Una cita Completada no se puede cancelar (409)")
    void completadaNoSeCancela_409() throws Exception {
        put("/api/citas/" + cita.getId() + "/estado?estado=Completada", tokenVeterinario)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("Completada"));

        put("/api/citas/" + cita.getId() + "/estado?estado=Cancelada", tokenVeterinario)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("No se puede cambiar una cita Completada a Cancelada"));
    }

    // ---------- Horario ocupado ----------

    @Test
    @DisplayName("No se puede agendar al mismo veterinario dos veces a la misma hora (409)")
    void horarioOcupado_409() throws Exception {
        post(urlAgendar(HORARIO), tokenVeterinario)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("ya tiene una cita agendada")));
    }

    @Test
    @DisplayName("Una cita cancelada libera el horario")
    void horarioLiberadoAlCancelar() throws Exception {
        delete("/api/citas/" + cita.getId(), tokenVeterinario).andExpect(status().isOk());

        post(urlAgendar(HORARIO), tokenVeterinario)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("Agendada"));
    }

    // ---------- Expediente incompleto ----------

    @Test
    @DisplayName("Un expediente sin diagnóstico ni tratamiento responde 400 con los campos que faltan")
    void expedienteIncompleto_400() throws Exception {
        String url = "/api/expedientes?mascotaId=" + mascotaCliente.getId() + "&veterinarioId=" + veterinario.getId();

        post(url, tokenVeterinario, """
                {"descripcion": "Consulta general", "diagnostico": "", "tratamiento": null}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Datos incompletos"))
                .andExpect(jsonPath("$.errores.diagnostico").value("El diagnóstico es obligatorio"))
                .andExpect(jsonPath("$.errores.tratamiento").value("El tratamiento es obligatorio"))
                .andExpect(jsonPath("$.errores.descripcion").doesNotExist());

        // No se guardó nada en el historial de la mascota.
        assertThat(expedienteRepository.findByMascotaId(mascotaCliente.getId())).isEmpty();
    }
}
