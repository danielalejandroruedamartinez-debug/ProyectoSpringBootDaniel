package com.logitrack.controller;

import com.logitrack.model.Auditoria;
import com.logitrack.model.OperacionAuditoria;
import com.logitrack.service.AuditoriaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Auditoría", description = "Registro de cambios (solo ADMIN)")
@RestController
@RequestMapping("/auditorias")
@RequiredArgsConstructor
public class AuditoriaController {

    private final AuditoriaService auditoriaService;

    @Operation(summary = "Listar todas las auditorías", description = "Más recientes primero")
    @GetMapping
    public List<Auditoria> listar() {
        return auditoriaService.listar();
    }

    @Operation(summary = "Auditorías por usuario")
    @GetMapping("/por-usuario")
    public List<Auditoria> porUsuario(@RequestParam String usuario) {
        return auditoriaService.porUsuario(usuario);
    }

    @Operation(summary = "Auditorías por tipo de operación", description = "INSERT, UPDATE o DELETE")
    @GetMapping("/por-operacion")
    public List<Auditoria> porOperacion(@RequestParam OperacionAuditoria operacion) {
        return auditoriaService.porOperacion(operacion);
    }
}
