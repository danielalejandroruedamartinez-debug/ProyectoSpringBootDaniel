package com.logitrack.config;

import com.logitrack.model.Auditable;
import com.logitrack.model.OperacionAuditoria;
import com.logitrack.security.UsuarioActual;
import jakarta.persistence.PostPersist;
import jakarta.persistence.PreRemove;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import org.hibernate.Hibernate;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.json.JsonMapper;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public class AuditoriaListener {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    @PostPersist
    public void despuesDeInsertar(Object entidad) {
        registrar(OperacionAuditoria.INSERT, entidad, null, aJson(entidad));
    }

    @PreUpdate
    public void antesDeActualizar(Object entidad) {
        // En este momento la fila en la BD todavía tiene los valores anteriores
        registrar(OperacionAuditoria.UPDATE, entidad, filaActual(entidad), aJson(entidad));
    }

    @PreRemove
    public void antesDeEliminar(Object entidad) {
        registrar(OperacionAuditoria.DELETE, entidad, aJson(entidad), null);
    }

    // ---------- auxiliares ----------

    private String aJson(Object entidad) {
        return MAPPER.writeValueAsString(entidad);
    }

    private String filaActual(Object entidad) {
        if (!(entidad instanceof Auditable auditable)) return null;
        Class<?> clase = Hibernate.getClass(entidad);
        String tabla = clase.getAnnotation(Table.class).name();
        JdbcTemplate jdbc = ContextoSpring.bean(JdbcTemplate.class);
        List<Map<String, Object>> filas =
                jdbc.queryForList("SELECT * FROM " + tabla + " WHERE id = ?", auditable.getId());
        return filas.isEmpty() ? null : MAPPER.writeValueAsString(filas.get(0));
    }

    private void registrar(OperacionAuditoria operacion, Object entidad, String anterior, String nuevo) {
        JdbcTemplate jdbc = ContextoSpring.bean(JdbcTemplate.class);
        jdbc.update("""
                INSERT INTO auditoria (operacion, fecha_hora, usuario, entidad, valor_anterior, valor_nuevo)
                VALUES (?, ?, ?, ?, ?, ?)
                """,
                operacion.name(),
                LocalDateTime.now(),
                UsuarioActual.nombre(),
                Hibernate.getClass(entidad).getSimpleName(),
                anterior,
                nuevo);
    }
}
