package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Recompensa;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Venta;
import com.petsalud.backendpetsalud.repository.RecompensaRepository;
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
 * Puntos automáticos por compra: 1 punto por cada $100.
 */
@ExtendWith(MockitoExtension.class)
class FidelizacionServiceImplTest {

    @Mock
    private RecompensaRepository recompensaRepository;

    @InjectMocks
    private FidelizacionServiceImpl fidelizacionService;

    private Usuario cliente;

    @BeforeEach
    void configurar() {
        ReflectionTestUtils.setField(fidelizacionService, "pesosPorPunto", 100);

        cliente = Usuario.builder()
                .id(3L)
                .rol(Rol.CLIENTE)
                .build();
    }

    @Test
    void debeOtorgarUnPuntoPorCada100Pesos() {
        Venta venta = Venta.builder()
                .id(10L)
                .usuario(cliente)
                .total(new BigDecimal("20980"))
                .build();

        when(recompensaRepository.save(any(Recompensa.class)))
                .thenAnswer(i -> i.getArgument(0));

        Optional<Recompensa> recompensa =
                fidelizacionService.otorgarPuntosPorCompra(venta);

        assertTrue(recompensa.isPresent());
        assertEquals(209, recompensa.get().getPuntos());
        assertSame(cliente, recompensa.get().getUsuario());
        assertTrue(recompensa.get().getDescripcion().contains("#10"));
    }

    @Test
    void noDebeOtorgarPuntosSiElTotalNoAlcanza() {
        Venta venta = Venta.builder()
                .usuario(cliente)
                .total(new BigDecimal("99"))
                .build();

        assertTrue(fidelizacionService.otorgarPuntosPorCompra(venta).isEmpty());

        verify(recompensaRepository, never()).save(any());
    }
}
