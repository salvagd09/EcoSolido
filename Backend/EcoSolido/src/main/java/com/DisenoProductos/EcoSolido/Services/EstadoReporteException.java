package com.DisenoProductos.EcoSolido.Services;

/** Cambio de estado que no respeta el flujo PENDIENTE -> EN_PROCESO -> VALIDADO/OBSERVADO: HTTP 409. */
public class EstadoReporteException extends RuntimeException {
    public EstadoReporteException(String message) {
        super(message);
    }
}
