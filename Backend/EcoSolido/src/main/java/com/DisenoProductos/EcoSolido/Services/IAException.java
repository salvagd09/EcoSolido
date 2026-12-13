package com.DisenoProductos.EcoSolido.Services;

/** Falla del servicio de IA (sin conexión, sin créditos, respuesta que no se entiende). Responde 503. */
public class IAException extends RuntimeException {
    public IAException(String message, Throwable cause) {
        super(message, cause);
    }
}
