package com.DisenoProductos.EcoSolido.Models.DTOs;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Resultado de comparar lo que la empresa declaró con lo que la IA leyó en la foto.
 * Es solo una ayuda para el ADMIN: la decisión de validar u observar sigue siendo suya.
 */
public record VerificacionIADTO(
        Resultado resultado,
        String resumen,
        List<CampoVerificado> campos,
        LocalDateTime fechaVerificacion
) {
    public enum Resultado {
        COINCIDE,            // ningún dato contradice lo declarado
        REVISAR,             // al menos un dato no coincide
        NO_ES_COMPROBANTE,   // la imagen no parece un comprobante de pago
        ILEGIBLE             // no se pudo leer ningún dato
    }

    public enum EstadoCampo { COINCIDE, NO_COINCIDE, NO_ENCONTRADO }

    public record CampoVerificado(String campo, String declarado, String leido, EstadoCampo estado) {}
}
