package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.service.RecordatorioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;

/**
 * Envío manual de recordatorios (/api/recordatorios). El envío automático diario lo hace RecordatorioProgramado.
 */
@Tag(name = "Notificaciones")
@RestController
@RequestMapping("/api/recordatorios")
public class RecordatorioController {

    @Autowired
    private RecordatorioService recordatorioService;

    /**
     * POST /api/recordatorios/enviar?fecha=2026-12-16
     * Seguridad: ADMIN.
     */
    @Operation(summary = "Enviar recordatorios de citas",
            description = "Envía una notificación al dueño de cada mascota con una cita Agendada en la fecha indicada "
                    + "(por defecto, mañana). No repite recordatorios ya enviados. La misma tarea se ejecuta sola "
                    + "todos los días a las 9:00. Rol: ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Recordatorios enviados",
                    content = @Content(examples = @ExampleObject(value = "{\"fecha\": \"2026-12-16\", \"enviados\": 3}"))),
            @ApiResponse(responseCode = "400", description = "Fecha con formato inválido", content = @Content),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content)
    })
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/enviar")
    public ResponseEntity<Map<String, Object>> enviarRecordatorios(
            @Parameter(description = "Día de las citas (AAAA-MM-DD, opcional)", example = "2026-12-16")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        LocalDate dia = fecha != null ? fecha : LocalDate.now(ZoneId.of("America/Santiago")).plusDays(1);
        int enviados = recordatorioService.enviarRecordatoriosDeCitas(dia);
        Map<String, Object> respuesta = Map.of("fecha", dia.toString(), "enviados", enviados);
        return ResponseEntity.ok(respuesta);
    }
}
