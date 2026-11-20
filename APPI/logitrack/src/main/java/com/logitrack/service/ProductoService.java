package com.logitrack.service;

import com.logitrack.exception.RecursoNoEncontradoException;
import com.logitrack.model.Producto;
import com.logitrack.repository.ProductoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductoService {

    private final ProductoRepository productoRepository;

    public List<Producto> listar() {
        return productoRepository.findAll();
    }

    public Producto obtener(Long id) {
        return productoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Producto no encontrado con id " + id));
    }

    public Producto crear(Producto producto) {
        producto.setId(null);
        producto.setStock(0); // el stock solo cambia con movimientos
        return productoRepository.save(producto);
    }

    public Producto actualizar(Long id, Producto datos) {
        Producto existente = obtener(id);
        existente.setNombre(datos.getNombre());
        existente.setCategoria(datos.getCategoria());
        existente.setPrecio(datos.getPrecio());
        // el stock no se modifica aquí
        return productoRepository.save(existente);
    }

    public void eliminar(Long id) {
        productoRepository.delete(obtener(id));
    }

    public List<Producto> stockBajo() {
        return productoRepository.findByStockLessThan(10);
    }
}
