package com.DisenoProductos.EcoSolido.Services;

/** No existe el reporte solicitado: se responde con HTTP 404. */
public class ReporteNoEncontradoException extends RuntimeException {
    public ReporteNoEncontradoException(String message) {
        super(message);
    }
}
