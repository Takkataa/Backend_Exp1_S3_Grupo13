package com.petsalud.backendpetsalud.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Activa las tareas programadas (@Scheduled), usadas para los recordatorios automáticos de citas.
 */
@Configuration
@EnableScheduling
public class ProgramacionConfig {
}
