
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
class ExpedienteMedicoServiceImplTest {

    @Mock
    private ExpedienteMedicoRepository expedienteMedicoRepository;

    @Mock
    private MascotaRepository mascotaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private ExpedienteMedicoServiceImpl expedienteService;

    private Mascota mascota;
    private Usuario veterinario;
    private ExpedienteMedico registro;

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

        registro = ExpedienteMedico.builder()
                .descripcion("Consulta general")
                .diagnostico("Otitis")
                .tratamiento("Gotas durante 7 días")
                .build();
    }

    @Test
    void debeCrearRegistroMedicoCompleto() {
        when(mascotaRepository.findById(1L))
                .thenReturn(Optional.of(mascota));

        when(usuarioRepository.findById(2L))
                .thenReturn(Optional.of(veterinario));

        when(expedienteMedicoRepository.save(
                any(ExpedienteMedico.class)))
                .thenAnswer(i -> i.getArgument(0));

        ExpedienteMedico resultado =
                expedienteService.agregarRegistro(
                        1L, 2L, registro);

        assertNotNull(resultado);
        assertNotNull(resultado.getFecha());
        assertEquals("Consulta general",
                resultado.getDescripcion());
        assertEquals("Otitis", resultado.getDiagnostico());
        assertEquals("Gotas durante 7 días",
                resultado.getTratamiento());

        assertSame(mascota, resultado.getMascota());
        assertSame(veterinario, resultado.getVeterinario());

        verify(expedienteMedicoRepository).save(registro);
    }

    @Test
    void debeRechazarMascotaInexistente() {
        when(mascotaRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> expedienteService.agregarRegistro(
                        99L, 2L, registro));

        verify(expedienteMedicoRepository, never())
                .save(any());
    }

    @Test
    void debeRechazarVeterinarioInexistente() {
        when(mascotaRepository.findById(1L))
                .thenReturn(Optional.of(mascota));

        when(usuarioRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> expedienteService.agregarRegistro(
                        1L, 99L, registro));

        verify(expedienteMedicoRepository, never())
                .save(any());
    }

    @Test
    void debeObtenerRegistroPorId() {
        when(expedienteMedicoRepository.findById(1L))
                .thenReturn(Optional.of(registro));

        Optional<ExpedienteMedico> resultado =
                expedienteService.obtenerRegistroPorId(1L);

        assertTrue(resultado.isPresent());
        assertEquals("Otitis",
                resultado.get().getDiagnostico());
    }

    @Test
    void debeListarHistorialDeMascota() {
        registro.setMascota(mascota);

        when(expedienteMedicoRepository.findByMascotaId(1L))
                .thenReturn(List.of(registro));

        List<ExpedienteMedico> resultado =
                expedienteService.listarRegistrosPorMascota(1L);

        assertEquals(1, resultado.size());
        assertSame(mascota, resultado.get(0).getMascota());
    }

    @Test
    void debeEliminarRegistroMedico() {
        expedienteService.eliminarRegistro(1L);

        verify(expedienteMedicoRepository).deleteById(1L);
    }
}
