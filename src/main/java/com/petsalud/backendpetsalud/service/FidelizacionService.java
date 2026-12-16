package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Recompensa;
import com.petsalud.backendpetsalud.entity.Venta;

import java.util.Optional;

/**
 * Programa de puntos: otorga puntos automáticamente por cada compra.
 */
public interface FidelizacionService {

    /**
     * Registra los puntos ganados por la venta (1 punto por cada $100, por defecto).
     *
     * @return la recompensa creada, o vacío si el total no alcanza para un punto
     */
    Optional<Recompensa> otorgarPuntosPorCompra(Venta venta);
}
