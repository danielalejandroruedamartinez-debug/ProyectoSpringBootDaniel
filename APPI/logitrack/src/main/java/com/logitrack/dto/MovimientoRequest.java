package com.logitrack.dto;

import com.logitrack.model.TipoMovimiento;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record MovimientoRequest(
        @NotNull(message = "El tipo de movimiento es obligatorio") TipoMovimiento tipo,
        Long bodegaOrigenId,
        Long bodegaDestinoId,
        @NotEmpty(message = "Debe incluir al menos un producto") @Valid List<DetalleRequest> detalles
) {
}