package com.logitrack.exception;

import java.time.LocalDateTime;
import java.util.Map;

public record ErrorRespuesta(
        LocalDateTime fecha,
        int status,
        String error,
        String mensaje,
        String ruta,
        Map<String, String> detalles   // errores por campo (solo en validaciones)
) {
}
