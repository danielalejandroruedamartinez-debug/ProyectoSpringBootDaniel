package com.logitrack.repository;

import com.logitrack.dto.ProductoMovido;
import com.logitrack.model.MovimientoDetalle;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface MovimientoDetalleRepository extends JpaRepository<MovimientoDetalle, Long> {

    @Query("""
            SELECT new com.logitrack.dto.ProductoMovido(d.producto.nombre, SUM(d.cantidad))
            FROM MovimientoDetalle d
            GROUP BY d.producto.id, d.producto.nombre
            ORDER BY SUM(d.cantidad) DESC
            """)
    List<ProductoMovido> productosMasMovidos(Pageable pageable);
}
