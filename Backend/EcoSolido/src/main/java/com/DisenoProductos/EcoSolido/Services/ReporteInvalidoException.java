package com.DisenoProductos.EcoSolido.Services;

/** Error de negocio al registrar un reporte: se responde con HTTP 400 y el mensaje. */
public class ReporteInvalidoException extends RuntimeException {
    public ReporteInvalidoException(String message) {
        super(message);
    }
}
