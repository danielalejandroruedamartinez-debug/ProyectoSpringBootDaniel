package com.logitrack.controller;

import com.logitrack.dto.ResumenResponse;
import com.logitrack.service.ReporteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Reportes", description = "Resumen general")
@RestController
@RequestMapping("/reportes")
@RequiredArgsConstructor
public class ReporteController {

    private final ReporteService reporteService;

    @Operation(summary = "Resumen general",
            description = "Stock total por bodega y los 5 productos más movidos")
    @GetMapping("/resumen")
    public ResumenResponse resumen() {
        return reporteService.resumen();
    }
}
