package com.logitrack.controller;

import com.logitrack.model.Bodega;
import com.logitrack.service.BodegaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Bodegas", description = "CRUD de bodegas")
@RestController
@RequestMapping("/bodegas")
@RequiredArgsConstructor
public class BodegaController {

    private final BodegaService bodegaService;

    @Operation(summary = "Listar bodegas")
    @GetMapping
    public List<Bodega> listar() {
        return bodegaService.listar();
    }

    @Operation(summary = "Obtener una bodega por id")
    @GetMapping("/{id}")
    public Bodega obtener(@PathVariable Long id) {
        return bodegaService.obtener(id);
    }

    @Operation(summary = "Crear bodega")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Bodega crear(@Valid @RequestBody Bodega bodega) {
        return bodegaService.crear(bodega);
    }

    @Operation(summary = "Actualizar bodega")
    @PutMapping("/{id}")
    public Bodega actualizar(@PathVariable Long id, @Valid @RequestBody Bodega bodega) {
        return bodegaService.actualizar(id, bodega);
    }

    @Operation(summary = "Eliminar bodega", description = "Solo ADMIN")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        bodegaService.eliminar(id);
    }
}
