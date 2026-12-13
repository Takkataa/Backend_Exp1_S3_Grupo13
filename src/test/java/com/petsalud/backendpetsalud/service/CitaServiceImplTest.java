
package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.*;
import com.petsalud.backendpetsalud.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CitaServiceImplTest {

    @Mock
    private CitaRepository citaRepository;

    @Mock
    private MascotaRepository mascotaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private CitaServiceImpl citaService;

    private Mascota mascota;
    private Usuario veterinario;
    private LocalDateTime fecha;

    @BeforeEach
    void configurar() {
        mascota = Mascota.builder()
                .id(1L)
                .nombre("Max")
                .build();

        veterinario = Usuario.builder()
                .id(2L)
                .rol(Rol.VETERINARIO)
                .build();

        fecha = LocalDateTime.now().plusDays(1);
    }

    @Test
    void debeAgendarCitaCorrectamente() {
        when(mascotaRepository.findById(1L))
                .thenReturn(Optional.of(mascota));

        when(usuarioRepository.findById(2L))
                .thenReturn(Optional.of(veterinario));

        when(citaRepository.save(any(Cita.class)))
                .thenAnswer(i -> i.getArgument(0));

        Cita resultado = citaService.agendarCita(
                1L, 2L, fecha, "Vacunación");

        assertNotNull(resultado);
        assertEquals("Agendada", resultado.getEstado());
        assertEquals(fecha, resultado.getFechaHora());
        assertEquals("Vacunación", resultado.getMotivo());
        assertSame(mascota, resultado.getMascota());
        assertSame(veterinario, resultado.getVeterinario());

        verify(citaRepository).save(any(Cita.class));
    }

    @Test
    void debeActualizarEstadoCita() {
        Cita cita = Cita.builder()
                .id(1L)
                .estado("Agendada")
                .build();

        when(citaRepository.findById(1L))
                .thenReturn(Optional.of(cita));

        when(citaRepository.save(any(Cita.class)))
                .thenAnswer(i -> i.getArgument(0));

        Cita resultado = citaService.actualizarEstadoCita(
                1L, "Completada");

        assertEquals("Completada", resultado.getEstado());

        verify(citaRepository).save(cita);
    }

    @Test
    void debeRechazarMascotaInexistente() {
        when(mascotaRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> citaService.agendarCita(
                        99L, 2L, fecha, "Consulta"));

        verify(citaRepository, never()).save(any());
    }

    @Test
    void debeRechazarVeterinarioInexistente() {
        when(mascotaRepository.findById(1L))
                .thenReturn(Optional.of(mascota));

        when(usuarioRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> citaService.agendarCita(
                        1L, 99L, fecha, "Consulta"));

        verify(citaRepository, never()).save(any());
    }

    @Test
    void debeRechazarUsuarioQueNoEsVeterinario() {
        Usuario cliente = Usuario.builder()
                .id(3L)
                .rol(Rol.CLIENTE)
                .build();

        when(mascotaRepository.findById(1L))
                .thenReturn(Optional.of(mascota));

        when(usuarioRepository.findById(3L))
                .thenReturn(Optional.of(cliente));

        assertThrows(IllegalArgumentException.class,
                () -> citaService.agendarCita(
                        1L, 3L, fecha, "Consulta"));

        verify(citaRepository, never()).save(any());
    }

    @Test
    void debeRechazarActualizacionDeCitaInexistente() {
        when(citaRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> citaService.actualizarEstadoCita(
                        99L, "Completada"));
    }

    // ---------------------------------------------------------------------------------------------
    // Reglas agregadas según la retroalimentación de la Sumativa 2 (ciclo rojo -> verde).
    // ---------------------------------------------------------------------------------------------

    @Test
    void debeCancelarCitaConservandolaConEstadoCancelada() {
        // Antes esta prueba esperaba deleteById, es decir, validaba el defecto. Ahora describe lo que
        // el sistema debería hacer: la cita se conserva con estado "Cancelada".
        Cita cita = Cita.builder()
                .id(1L)
                .estado("Agendada")
                .build();

        when(citaRepository.findById(1L))
                .thenReturn(Optional.of(cita));

        when(citaRepository.save(any(Cita.class)))
                .thenAnswer(i -> i.getArgument(0));

        Cita resultado = citaService.cancelarCita(1L);

        assertEquals("Cancelada", resultado.getEstado());
        verify(citaRepository).save(cita);
        verify(citaRepository, never()).deleteById(any());
    }

    @Test
    void debeRechazarCancelacionDeCitaCompletada() {
        Cita cita = Cita.builder()
                .id(1L)
                .estado("Completada")
                .build();

        when(citaRepository.findById(1L))
                .thenReturn(Optional.of(cita));

        assertThrows(ConflictoException.class,
                () -> citaService.cancelarCita(1L));

        assertEquals("Completada", cita.getEstado());
        verify(citaRepository, never()).save(any());
    }

    @Test
    void debeRechazarEstadoInvalido() {
        assertThrows(IllegalArgumentException.class,
                () -> citaService.actualizarEstadoCita(
                        1L, "Terminada"));

        verify(citaRepository, never()).save(any());
    }

    @Test
    void debeRechazarCambioDesdeEstadoFinal() {
        Cita cita = Cita.builder()
                .id(1L)
                .estado("Cancelada")
                .build();

        when(citaRepository.findById(1L))
                .thenReturn(Optional.of(cita));

        assertThrows(ConflictoException.class,
                () -> citaService.actualizarEstadoCita(
                        1L, "Completada"));

        assertEquals("Cancelada", cita.getEstado());
        verify(citaRepository, never()).save(any());
    }

    @Test
    void debeRechazarHorarioOcupado() {
        when(mascotaRepository.findById(1L))
                .thenReturn(Optional.of(mascota));

        when(usuarioRepository.findById(2L))
                .thenReturn(Optional.of(veterinario));

        when(citaRepository.existsByVeterinarioIdAndFechaHoraAndEstadoNot(
                2L, fecha, "Cancelada"))
                .thenReturn(true);

        assertThrows(ConflictoException.class,
                () -> citaService.agendarCita(
                        1L, 2L, fecha, "Consulta"));

        verify(citaRepository, never()).save(any());
    }
}
