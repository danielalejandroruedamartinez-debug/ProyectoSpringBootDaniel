package com.logitrack.repository;

import com.logitrack.model.Auditoria;
import com.logitrack.model.OperacionAuditoria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditoriaRepository extends JpaRepository<Auditoria, Long> {
    List<Auditoria> findByUsuarioOrderByFechaHoraDesc(String usuario);
    List<Auditoria> findByOperacionOrderByFechaHoraDesc(OperacionAuditoria operacion);
    List<Auditoria> findAllByOrderByFechaHoraDesc();
}
