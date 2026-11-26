package com.logitrack.controller;

import com.logitrack.dto.MovimientoRequest;
import com.logitrack.dto.MovimientoResponse;
import com.logitrack.service.MovimientoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@Tag(name = "Movimientos", description = "Entradas, salidas y transferencias")
@RestController
@RequestMapping("/movimientos")
@RequiredArgsConstructor
public class MovimientoController {

    private final MovimientoService movimientoService;

    @Operation(summary = "Registrar movimiento",
            description = "ENTRADA: solo destino. SALIDA: solo origen. TRANSFERENCIA: origen y destino distintos.")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MovimientoResponse registrar(@Valid @RequestBody MovimientoRequest request) {
        return movimientoService.registrar(request);
    }

    @Operation(summary = "Listar todos los movimientos")
    @GetMapping
    public List<MovimientoResponse> listar() {
        return movimientoService.listar();
    }

    @Operation(summary = "Movimientos por rango de fechas", description = "Fechas en formato AAAA-MM-DD")
    @GetMapping("/entre-fechas")
    public List<MovimientoResponse> porRangoFechas(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return movimientoService.porRangoFechas(desde, hasta);
    }

    @Operation (summary = "Listar los 10 movimentos mas recientes")
    @GetMapping("/movimientos/recientes")
    public ResponseEntity<List<MovimientoResponse>> listarRecientes(){
        return ResponseEntity.ok(movimientoService.listarRecientes());
    }


    @Operation(summary = "Obtener un movimiento por id")
    @GetMapping("/{id}")
    public MovimientoResponse obtener(@PathVariable Long id) {
        return movimientoService.obtener(id);
    }
}
