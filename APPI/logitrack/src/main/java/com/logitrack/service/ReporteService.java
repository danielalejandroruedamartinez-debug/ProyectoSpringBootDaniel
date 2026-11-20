package com.logitrack.service;

import com.logitrack.dto.ResumenResponse;
import com.logitrack.repository.MovimientoDetalleRepository;
import com.logitrack.repository.StockBodegaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReporteService {

    private final StockBodegaRepository stockBodegaRepository;
    private final MovimientoDetalleRepository movimientoDetalleRepository;

    @Transactional(readOnly = true)
    public ResumenResponse resumen() {
        return new ResumenResponse(
                stockBodegaRepository.stockTotalPorBodega(),
                movimientoDetalleRepository.productosMasMovidos(PageRequest.of(0, 5)));
    }
}
