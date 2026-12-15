package com.petsalud.backendpetsalud.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;

/**
 * Tarea programada: todos los días (por defecto a las 9:00, hora de Chile) envía los recordatorios
 * de las citas del día siguiente. El horario se cambia con app.recordatorios.cron; "-" la desactiva.
 */
@Component
public class RecordatorioProgramado {

    private static final Logger log = LoggerFactory.getLogger(RecordatorioProgramado.class);
    private static final ZoneId CHILE = ZoneId.of("America/Santiago");

    @Autowired
    private RecordatorioService recordatorioService;

    @Scheduled(cron = "${app.recordatorios.cron:0 0 9 * * *}", zone = "America/Santiago")
    public void enviarRecordatoriosDeManana() {
        LocalDate manana = LocalDate.now(CHILE).plusDays(1);
        int enviados = recordatorioService.enviarRecordatoriosDeCitas(manana);
        log.info("RECORDATORIOS fecha={} enviados={}", manana, enviados);
    }
}
