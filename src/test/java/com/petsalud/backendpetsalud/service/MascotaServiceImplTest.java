
package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.*;
import com.petsalud.backendpetsalud.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MascotaServiceImplTest {

    @Mock
    private MascotaRepository mascotaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private MascotaServiceImpl mascotaService;

    private Mascota mascota;
    private Usuario propietario;

    @BeforeEach
    void configurar() {
        propietario = Usuario.builder()
                .id(1L)
                .rol(Rol.CLIENTE)
                .build();

        mascota = Mascota.builder()
                .id(1L)
                .nombre("Max")
                .especie("Perro")
                .raza("Labrador")
                .build();
    }

    @Test
    void debeRegistrarMascotaConPropietario() {
        when(usuarioRepository.findById(1L))
                .thenReturn(Optional.of(propietario));

        when(mascotaRepository.save(any(Mascota.class)))
                .thenAnswer(i -> i.getArgument(0));

        Mascota resultado =
                mascotaService.registrarMascota(mascota, 1L);

        assertNotNull(resultado);
        assertEquals("Max", resultado.getNombre());
        assertSame(propietario, resultado.getPropietario());

        verify(mascotaRepository).save(mascota);
    }

    @Test
    void debeRechazarPropietarioInexistente() {
        when(usuarioRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> mascotaService.registrarMascota(
                        mascota, 99L));

        verify(mascotaRepository, never()).save(any());
    }

    @Test
    void debeActualizarMascotaSinCambiarPropietario() {
        mascota.setPropietario(propietario);

        Mascota datosNuevos = Mascota.builder()
                .nombre("Maximiliano")
                .especie("Perro")
                .raza("Labrador")
                .propietario(Usuario.builder().id(99L).build())
                .build();

        when(mascotaRepository.findById(1L))
                .thenReturn(Optional.of(mascota));

        when(mascotaRepository.save(any(Mascota.class)))
                .thenAnswer(i -> i.getArgument(0));

        Mascota resultado =
                mascotaService.actualizarMascota(
                        1L, datosNuevos);

        assertEquals("Maximiliano", resultado.getNombre());
        assertSame(propietario, resultado.getPropietario());
    }

    @Test
    void debeListarMascotasPorPropietario() {
        mascota.setPropietario(propietario);

        when(mascotaRepository.findByPropietarioId(1L))
                .thenReturn(List.of(mascota));

        List<Mascota> resultado =
                mascotaService.listarMascotasPorPropietario(1L);

        assertEquals(1, resultado.size());
        assertSame(propietario,
                resultado.get(0).getPropietario());
    }

    @Test
    void debeConservarRelacionConCitasYExpedientes() {
        mascota.setPropietario(propietario);

        Cita cita = Cita.builder()
                .id(1L)
                .mascota(mascota)
                .estado("Agendada")
                .build();

        ExpedienteMedico expediente =
                ExpedienteMedico.builder()
                        .id(1L)
                        .mascota(mascota)
                        .diagnostico("Control sano")
                        .build();

        mascota.setCitas(List.of(cita));
        mascota.setExpedientesMedicos(List.of(expediente));

        when(mascotaRepository.findById(1L))
                .thenReturn(Optional.of(mascota));

        when(mascotaRepository.save(any(Mascota.class)))
                .thenAnswer(i -> i.getArgument(0));

        Mascota datosNuevos = Mascota.builder()
                .nombre("Max actualizado")
                .build();

        Mascota resultado =
                mascotaService.actualizarMascota(
                        1L, datosNuevos);

        assertEquals(1, resultado.getCitas().size());
        assertEquals(1,
                resultado.getExpedientesMedicos().size());

        assertSame(resultado,
                resultado.getCitas().get(0).getMascota());

        assertSame(resultado,
                resultado.getExpedientesMedicos()
                        .get(0).getMascota());

        assertSame(propietario, resultado.getPropietario());
    }

    @Test
    void debeRechazarActualizacionDeMascotaInexistente() {
        when(mascotaRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> mascotaService.actualizarMascota(
                        99L, mascota));
    }
}
