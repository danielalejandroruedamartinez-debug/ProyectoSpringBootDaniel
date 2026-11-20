package com.logitrack.dto;

import com.logitrack.model.TipoMovimiento;

import java.time.LocalDateTime;
import java.util.List;

public record MovimientoResponse(
        Long id,
        LocalDateTime fecha,
        TipoMovimiento tipo,
        String usuario,
        String bodegaOrigen,
        String bodegaDestino,
        List<DetalleResponse> detalles
) {
}
