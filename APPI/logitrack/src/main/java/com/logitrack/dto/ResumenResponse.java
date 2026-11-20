package com.logitrack.dto;

import java.util.List;

public record ResumenResponse(List<StockPorBodega> stockPorBodega, List<ProductoMovido> productosMasMovidos) {
}
