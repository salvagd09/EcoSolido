package com.DisenoProductos.EcoSolido.Services;

/**
 * Zona aproximada (rectángulo) que cubre el distrito de Carabayllo.
 * Debe coincidir con frontend/Web-app/src/utils/limitesCarabayllo.js.
 */
public final class LimitesCarabayllo {
    public static final double SUR = -11.95;
    public static final double NORTE = -11.62;
    public static final double OESTE = -77.13;
    public static final double ESTE = -76.83;

    private LimitesCarabayllo() {
    }

    public static boolean contiene(Double latitud, Double longitud) {
        if (latitud == null || longitud == null || latitud.isNaN() || longitud.isNaN()) {
            return false;
        }
        return latitud >= SUR && latitud <= NORTE && longitud >= OESTE && longitud <= ESTE;
    }
}
