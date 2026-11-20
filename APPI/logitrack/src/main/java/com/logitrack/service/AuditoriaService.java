package com.logitrack.service;

import com.logitrack.model.Auditoria;
import com.logitrack.model.OperacionAuditoria;
import com.logitrack.repository.AuditoriaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AuditoriaService {

    private final AuditoriaRepository auditoriaRepository;

    public List<Auditoria> listar() {
        return auditoriaRepository.findAllByOrderByFechaHoraDesc();
    }

    public List<Auditoria> porUsuario(String usuario) {
        return auditoriaRepository.findByUsuarioOrderByFechaHoraDesc(usuario);
    }

    public List<Auditoria> porOperacion(OperacionAuditoria operacion) {
        return auditoriaRepository.findByOperacionOrderByFechaHoraDesc(operacion);
    }
}
