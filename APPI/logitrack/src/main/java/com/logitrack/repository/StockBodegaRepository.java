package com.logitrack.repository;

import com.logitrack.dto.StockPorBodega;
import com.logitrack.model.StockBodega;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface StockBodegaRepository extends JpaRepository<StockBodega, Long> {
    Optional<StockBodega> findByBodegaIdAndProductoId(Long bodegaId, Long productoId);

    @Query("""
        SELECT new com.logitrack.dto.StockPorBodega(s.bodega.nombre, SUM(s.cantidad))
        FROM StockBodega s
        GROUP BY s.bodega.id, s.bodega.nombre
        ORDER BY SUM(s.cantidad) DESC
        """)
    List<StockPorBodega> stockTotalPorBodega();
}