package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.EstadoCita;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.CitaRepository;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import com.petsalud.backendpetsalud.service.CitaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Lógica de negocio de citas veterinarias.
 */
@Service
public class CitaServiceImpl implements CitaService {

    // Repositorio de citas.
    @Autowired
    private CitaRepository citaRepository;

    // Repositorio de mascotas (para validar la mascota de la cita).
    @Autowired
    private MascotaRepository mascotaRepository;

    // Repositorio de usuarios (para validar al veterinario).
    @Autowired
    private UsuarioRepository usuarioRepository;

    @Override
    @Transactional
    public Cita agendarCita(Long mascotaId, Long veterinarioId, LocalDateTime fechaHora, String motivo) {
        // Se valida que la mascota y el veterinario existan; si no, se lanza IllegalArgumentException.
        Mascota mascota = mascotaRepository.findById(mascotaId)
                .orElseThrow(() -> new IllegalArgumentException("Mascota no encontrada"));

        Usuario veterinario = usuarioRepository.findById(veterinarioId)
                .orElseThrow(() -> new IllegalArgumentException("Veterinario no encontrado"));

        if (veterinario.getRol() != Rol.VETERINARIO) {
            throw new IllegalArgumentException("El usuario indicado no es veterinario");
        }

        // El veterinario no puede tener dos citas activas a la misma hora (una cancelada libera el horario).
        if (citaRepository.existsByVeterinarioIdAndFechaHoraAndEstadoNot(
                veterinario.getId(), fechaHora, EstadoCita.CANCELADA.getValor())) {
            throw new ConflictoException("El veterinario ya tiene una cita agendada el " + fechaHora);
        }

        // Se construye la cita con estado inicial "Agendada".
        Cita cita = Cita.builder()
                .mascota(mascota)
                .veterinario(veterinario)
                .fechaHora(fechaHora)
                .motivo(motivo)
                .estado(EstadoCita.AGENDADA.getValor())
                .build();

        return citaRepository.save(cita);
    }

    @Override
    public Optional<Cita> obtenerCitaPorId(Long id) {
        return citaRepository.findById(id);
    }

    @Override
    public List<Cita> listarTodasLasCitas() {
        return citaRepository.findAll();
    }

    @Override
    @Transactional
    public Cita actualizarEstadoCita(Long id, String nuevoEstado) {
        // Primero se valida el texto: un estado inexistente es un error del cliente (400).
        EstadoCita destino = EstadoCita.desde(nuevoEstado);
        Cita cita = citaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Cita no encontrada"));
        return cambiarEstado(cita, destino);
    }

    @Override
    @Transactional
    public Cita cancelarCita(Long id) {
        // La cita no se elimina de la base de datos, así se conserva el historial de la mascota.
        // El servicio la marca como "Cancelada", lo que además libera el horario del veterinario.
        Cita cita = citaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Cita no encontrada"));
        return cambiarEstado(cita, EstadoCita.CANCELADA);
    }

    /**
     * Aplica la transición si está permitida (Agendada -> Completada | Cancelada).
     * Desde un estado final no se puede cambiar: responde 409.
     */
    private Cita cambiarEstado(Cita cita, EstadoCita destino) {
        EstadoCita actual = EstadoCita.desde(cita.getEstado());
        if (!actual.puedeCambiarA(destino)) {
            throw new ConflictoException("No se puede cambiar una cita " + actual.getValor()
                    + " a " + destino.getValor());
        }
        cita.setEstado(destino.getValor());
        return citaRepository.save(cita);
    }

    @Override
    public List<Cita> listarCitasPorMascota(Long mascotaId) {
        return citaRepository.findByMascotaId(mascotaId);
    }

    @Override
    public List<Cita> listarCitasPorVeterinario(Long veterinarioId) {
        return citaRepository.findByVeterinarioId(veterinarioId);
    }

    @Override
    public List<Cita> listarCitasEntreFechas(LocalDateTime inicio, LocalDateTime fin) {
        return citaRepository.findByFechaHoraBetween(inicio, fin);
    }
}

