package com.petsalud.backendpetsalud.service;

import java.time.LocalDate;

/**
 * Recordatorios automáticos de citas (controles, vacunas, desparasitaciones).
 */
public interface RecordatorioService {

    /**
     * Envía una notificación al dueño de cada mascota con una cita Agendada en el día indicado.
     * No repite un recordatorio que ya se envió.
     *
     * @return cantidad de recordatorios enviados
     */
    int enviarRecordatoriosDeCitas(LocalDate dia);
}
