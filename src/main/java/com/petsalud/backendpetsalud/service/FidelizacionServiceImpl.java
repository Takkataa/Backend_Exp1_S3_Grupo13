package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Recompensa;
import com.petsalud.backendpetsalud.entity.Venta;
import com.petsalud.backendpetsalud.repository.RecompensaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Otorga puntos de fidelización por compras. La equivalencia se configura con app.fidelizacion.pesos-por-punto.
 */
@Service
public class FidelizacionServiceImpl implements FidelizacionService {

    @Autowired
    private RecompensaRepository recompensaRepository;

    // Pesos de compra necesarios para ganar 1 punto.
    @Value("${app.fidelizacion.pesos-por-punto:100}")
    private int pesosPorPunto;

    @Override
    public Optional<Recompensa> otorgarPuntosPorCompra(Venta venta) {
        if (venta == null || venta.getTotal() == null || venta.getUsuario() == null || pesosPorPunto <= 0) {
            return Optional.empty();
        }
        int puntos = venta.getTotal()
                .divide(BigDecimal.valueOf(pesosPorPunto), 0, RoundingMode.DOWN)
                .intValue();
        if (puntos <= 0) {
            return Optional.empty();
        }
        Recompensa recompensa = Recompensa.builder()
                .puntos(puntos)
                .descripcion("Compra" + (venta.getId() != null ? " #" + venta.getId() : "")
                        + " por $" + venta.getTotal().toPlainString())
                .fecha(LocalDateTime.now())
                .usuario(venta.getUsuario())
                .build();
        return Optional.of(recompensaRepository.save(recompensa));
    }
}
