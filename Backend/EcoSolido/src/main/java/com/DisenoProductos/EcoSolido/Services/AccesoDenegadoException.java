package com.DisenoProductos.EcoSolido.Services;

/** El usuario no tiene el rol necesario para la acción: se responde con HTTP 403. */
public class AccesoDenegadoException extends RuntimeException {
    public AccesoDenegadoException(String message) {
        super(message);
    }
}
