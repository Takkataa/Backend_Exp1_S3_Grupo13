package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.EstadoCita;
import com.petsalud.backendpetsalud.entity.Notificacion;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.CitaRepository;
import com.petsalud.backendpetsalud.repository.NotificacionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Envía recordatorios de las citas de un día. RecordatorioProgramado lo ejecuta todos los días y un
 * ADMIN también puede lanzarlo manualmente desde POST /api/recordatorios/enviar.
 */
@Service
public class RecordatorioServiceImpl implements RecordatorioService {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    @Autowired
    private CitaRepository citaRepository;

    @Autowired
    private NotificacionRepository notificacionRepository;

    @Override
    @Transactional
    public int enviarRecordatoriosDeCitas(LocalDate dia) {
        int enviados = 0;
        for (Cita cita : citaRepository.findByFechaHoraBetween(dia.atStartOfDay(), dia.plusDays(1).atStartOfDay().minusNanos(1))) {
            if (!EstadoCita.AGENDADA.getValor().equals(cita.getEstado())
                    || cita.getMascota() == null || cita.getMascota().getPropietario() == null) {
                continue;
            }
            Usuario dueno = cita.getMascota().getPropietario();
            String mensaje = "Recordatorio: " + cita.getMascota().getNombre() + " tiene una cita el "
                    + cita.getFechaHora().format(FECHA) + " a las " + cita.getFechaHora().format(HORA)
                    + (cita.getMotivo() != null ? " (" + cita.getMotivo() + ")" : "") + ".";
            if (notificacionRepository.existsByUsuarioIdAndMensaje(dueno.getId(), mensaje)) {
                continue;
            }
            notificacionRepository.save(Notificacion.builder()
                    .mensaje(mensaje)
                    .tipo("Recordatorio")
                    .fecha(LocalDateTime.now())
                    .leida(false)
                    .usuario(dueno)
                    .build());
            enviados++;
        }
        return enviados;
    }
}
