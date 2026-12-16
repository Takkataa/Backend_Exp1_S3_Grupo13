package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.*;
import com.petsalud.backendpetsalud.repository.CitaRepository;
import com.petsalud.backendpetsalud.repository.NotificacionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Recordatorios automáticos de citas.
 */
@ExtendWith(MockitoExtension.class)
class RecordatorioServiceImplTest {

    @Mock
    private CitaRepository citaRepository;

    @Mock
    private NotificacionRepository notificacionRepository;

    @InjectMocks
    private RecordatorioServiceImpl recordatorioService;

    private final LocalDate manana = LocalDate.of(2026, 12, 21);
    private Usuario dueno;
    private Mascota mascota;

    @BeforeEach
    void configurar() {
        dueno = Usuario.builder()
                .id(3L)
                .rol(Rol.CLIENTE)
                .build();

        mascota = Mascota.builder()
                .id(1L)
                .nombre("Firulais")
                .propietario(dueno)
                .build();
    }

    private Cita cita(String estado) {
        return Cita.builder()
                .fechaHora(manana.atTime(10, 30))
                .estado(estado)
                .motivo("Vacuna antirrábica")
                .mascota(mascota)
                .build();
    }

    @Test
    void debeNotificarAlDuenoSoloLasCitasAgendadas() {
        when(citaRepository.findByFechaHoraBetween(any(), any()))
                .thenReturn(List.of(cita("Agendada"), cita("Cancelada")));

        when(notificacionRepository.existsByUsuarioIdAndMensaje(eq(3L), anyString()))
                .thenReturn(false);

        int enviados = recordatorioService.enviarRecordatoriosDeCitas(manana);

        assertEquals(1, enviados);

        ArgumentCaptor<Notificacion> captor = ArgumentCaptor.forClass(Notificacion.class);
        verify(notificacionRepository).save(captor.capture());

        Notificacion notificacion = captor.getValue();
        assertEquals("Recordatorio", notificacion.getTipo());
        assertSame(dueno, notificacion.getUsuario());
        assertFalse(notificacion.getLeida());
        assertTrue(notificacion.getMensaje().contains("Firulais"));
        assertTrue(notificacion.getMensaje().contains("21/12/2026 a las 10:30"));
    }

    @Test
    void noDebeRepetirUnRecordatorioYaEnviado() {
        when(citaRepository.findByFechaHoraBetween(any(), any()))
                .thenReturn(List.of(cita("Agendada")));

        when(notificacionRepository.existsByUsuarioIdAndMensaje(eq(3L), anyString()))
                .thenReturn(true);

        assertEquals(0, recordatorioService.enviarRecordatoriosDeCitas(manana));

        verify(notificacionRepository, never()).save(any());
    }
}
