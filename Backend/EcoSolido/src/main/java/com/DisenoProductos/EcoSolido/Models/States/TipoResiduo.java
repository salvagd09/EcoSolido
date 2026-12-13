package com.DisenoProductos.EcoSolido.Models.States;

public enum TipoResiduo {
    PAPEL("Papel", 20),
    CARTON("Cartón", 20),
    PET("Botellas PET", 20),
    PLASTICO_DURO("Plástico duro", 20),
    VIDRIO("Vidrio", 50),
    METAL_ENVASES("Latas y envases metálicos", 50),
    TETRAPAK("Tetra Pak", 20);

    private final String etiqueta;
    /** Puntos que gana la empresa por cada kg VALIDADO de este residuo. */
    private final int puntosPorKg;

    TipoResiduo(String etiqueta, int puntosPorKg) {
        this.etiqueta = etiqueta;
        this.puntosPorKg = puntosPorKg;
    }

    public String getEtiqueta() { return etiqueta; }
    public int getPuntosPorKg() { return puntosPorKg; }

    /** Puntos por un peso dado; las fracciones de punto se descartan (12.5 kg de papel = 250 pts). */
    public int calcularPuntos(java.math.BigDecimal pesoKg) {
        return pesoKg.multiply(java.math.BigDecimal.valueOf(puntosPorKg))
                .setScale(0, java.math.RoundingMode.DOWN)
                .intValueExact();
    }
}
