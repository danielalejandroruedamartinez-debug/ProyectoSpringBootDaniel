package com.logitrack.service;

import com.logitrack.exception.RecursoNoEncontradoException;
import com.logitrack.model.Bodega;
import com.logitrack.repository.BodegaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BodegaService {

    private final BodegaRepository bodegaRepository;

    public List<Bodega> listar() {
        return bodegaRepository.findAll();
    }

    public Bodega obtener(Long id) {
        return bodegaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Bodega no encontrada con id " + id));
    }

    public Bodega crear(Bodega bodega) {
        bodega.setId(null); // evita que el cliente fuerce un id
        return bodegaRepository.save(bodega);
    }

    public Bodega actualizar(Long id, Bodega datos) {
        Bodega existente = obtener(id);
        existente.setNombre(datos.getNombre());
        existente.setUbicacion(datos.getUbicacion());
        existente.setCapacidad(datos.getCapacidad());
        existente.setEncargado(datos.getEncargado());
        return bodegaRepository.save(existente);
    }

    public void eliminar(Long id) {
        Bodega existente = obtener(id);
        bodegaRepository.delete(existente);
    }
}
