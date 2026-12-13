package com.DisenoProductos.EcoSolido.Models.States;

/**
 * Flujo de revisión del ADMIN: PENDIENTE -> EN_PROCESO -> VALIDADO u OBSERVADO.
 * Solo los reportes VALIDADO suman a la meta y a los beneficios.
 */
public enum ReporteEstados {
    PENDIENTE, EN_PROCESO, VALIDADO, OBSERVADO;

    /** true si el ADMIN puede pasar un reporte de este estado al estado {@code destino}. */
    public boolean puedeCambiarA(ReporteEstados destino) {
        return switch (this) {
            case PENDIENTE -> destino == EN_PROCESO;
            case EN_PROCESO -> destino == VALIDADO || destino == OBSERVADO;
            case VALIDADO, OBSERVADO -> false;
        };
    }
}
