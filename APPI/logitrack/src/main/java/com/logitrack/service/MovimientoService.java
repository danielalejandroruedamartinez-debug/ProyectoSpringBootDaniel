package com.logitrack.service;

import com.logitrack.dto.*;
import com.logitrack.exception.RecursoNoEncontradoException;
import com.logitrack.exception.ReglaNegocioException;
import com.logitrack.model.*;
import com.logitrack.repository.*;
import com.logitrack.security.UsuarioActual;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MovimientoService {

    private final MovimientoRepository movimientoRepository;
    private final BodegaRepository bodegaRepository;
    private final ProductoRepository productoRepository;
    private final StockBodegaRepository stockBodegaRepository;
    private final UsuarioRepository usuarioRepository;

    @Transactional
    public MovimientoResponse registrar(MovimientoRequest req) {
        Bodega origen = null;
        Bodega destino = null;

        // 1. Validar las bodegas según el tipo
        switch (req.tipo()) {
            case ENTRADA -> {
                if (req.bodegaDestinoId() == null || req.bodegaOrigenId() != null)
                    throw new ReglaNegocioException("Una ENTRADA requiere solo bodega destino");
                destino = buscarBodega(req.bodegaDestinoId());
            }
            case SALIDA -> {
                if (req.bodegaOrigenId() == null || req.bodegaDestinoId() != null)
                    throw new ReglaNegocioException("Una SALIDA requiere solo bodega origen");
                origen = buscarBodega(req.bodegaOrigenId());
            }
            case TRANSFERENCIA -> {
                if (req.bodegaOrigenId() == null || req.bodegaDestinoId() == null)
                    throw new ReglaNegocioException("Una TRANSFERENCIA requiere bodega origen y destino");
                if (req.bodegaOrigenId().equals(req.bodegaDestinoId()))
                    throw new ReglaNegocioException("La bodega origen y destino deben ser distintas");
                origen = buscarBodega(req.bodegaOrigenId());
                destino = buscarBodega(req.bodegaDestinoId());
            }
        }

        // 2. Crear el movimiento
        Movimiento mov = new Movimiento();
        mov.setFecha(LocalDateTime.now());
        mov.setTipo(req.tipo());
        mov.setBodegaOrigen(origen);
        mov.setBodegaDestino(destino);
        mov.setUsuario(usuarioRepository.findByUsername(UsuarioActual.nombre()).orElse(null));

        // 3. Procesar cada producto y mover el stock
        for (DetalleRequest d : req.detalles()) {
            Producto producto = productoRepository.findById(d.productoId())
                    .orElseThrow(() -> new RecursoNoEncontradoException(
                            "Producto no encontrado con id " + d.productoId()));

            switch (req.tipo()) {
                case ENTRADA -> {
                    sumar(destino, producto, d.cantidad());
                    producto.setStock(producto.getStock() + d.cantidad());
                }
                case SALIDA -> {
                    restar(origen, producto, d.cantidad());
                    producto.setStock(producto.getStock() - d.cantidad());
                }
                case TRANSFERENCIA -> {
                    restar(origen, producto, d.cantidad());
                    sumar(destino, producto, d.cantidad());
                    // el stock total del producto no cambia
                }
            }
            productoRepository.save(producto);

            MovimientoDetalle detalle = new MovimientoDetalle();
            detalle.setMovimiento(mov);
            detalle.setProducto(producto);
            detalle.setCantidad(d.cantidad());
            mov.getDetalles().add(detalle);
        }

        return aRespuesta(movimientoRepository.save(mov));
    }

    @Transactional(readOnly = true)
    public List<MovimientoResponse> listar() {
        return movimientoRepository.findAll().stream().map(this::aRespuesta).toList();
    }

    @Transactional(readOnly = true)
    public List<MovimientoResponse> listarRecientes() {
        return movimientoRepository.findTop10ByOrdenByDesc()
                .stream()
                .map(this::aRespuesta)
                .toList();
    }

    @Transactional(readOnly = true)
    public MovimientoResponse obtener(Long id) {
        return movimientoRepository.findById(id)
                .map(this::aRespuesta)
                .orElseThrow(() -> new RecursoNoEncontradoException("Movimiento no encontrado con id " + id));
    }

    // ---------- auxiliares ----------

    private Bodega buscarBodega(Long id) {
        return bodegaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Bodega no encontrada con id " + id));
    }

    private void sumar(Bodega bodega, Producto producto, int cantidad) {
        StockBodega stock = stockBodegaRepository
                .findByBodegaIdAndProductoId(bodega.getId(), producto.getId())
                .orElseGet(() -> {
                    StockBodega nuevo = new StockBodega();
                    nuevo.setBodega(bodega);
                    nuevo.setProducto(producto);
                    nuevo.setCantidad(0);
                    return nuevo;
                });
        stock.setCantidad(stock.getCantidad() + cantidad);
        stockBodegaRepository.save(stock);
    }

    private void restar(Bodega bodega, Producto producto, int cantidad) {
        StockBodega stock = stockBodegaRepository
                .findByBodegaIdAndProductoId(bodega.getId(), producto.getId())
                .orElseThrow(() -> new ReglaNegocioException(
                        "No hay stock de '" + producto.getNombre() + "' en " + bodega.getNombre()));
        if (stock.getCantidad() < cantidad)
            throw new ReglaNegocioException("Stock insuficiente de '" + producto.getNombre()
                    + "' en " + bodega.getNombre() + " (disponible: " + stock.getCantidad() + ")");
        stock.setCantidad(stock.getCantidad() - cantidad);
        stockBodegaRepository.save(stock);
    }

    private MovimientoResponse aRespuesta(Movimiento m) {
        List<DetalleResponse> detalles = m.getDetalles().stream()
                .map(d -> new DetalleResponse(d.getProducto().getId(), d.getProducto().getNombre(), d.getCantidad()))
                .toList();
        return new MovimientoResponse(
                m.getId(), m.getFecha(), m.getTipo(),
                m.getUsuario() != null ? m.getUsuario().getUsername() : "sistema",
                m.getBodegaOrigen() != null ? m.getBodegaOrigen().getNombre() : null,
                m.getBodegaDestino() != null ? m.getBodegaDestino().getNombre() : null,
                detalles);
    }

    @Transactional(readOnly = true)
    public List<MovimientoResponse> porRangoFechas(LocalDate desde, LocalDate hasta) {
        if (desde.isAfter(hasta))
            throw new ReglaNegocioException("La fecha 'desde' no puede ser posterior a 'hasta'");
        return movimientoRepository
                .findByFechaBetween(desde.atStartOfDay(), hasta.atTime(LocalTime.MAX))
                .stream().map(this::aRespuesta).toList();
    }
}
