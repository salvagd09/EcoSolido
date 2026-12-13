package com.DisenoProductos.EcoSolido.Models.DTOs;

import java.math.BigDecimal;

/**
 * Resumen de los reportes de una empresa para "Seguimiento de Reportes".
 * Solo kgValidados cuenta para la meta del Programa RECICLA.
 * kgPorRevisar suma los reportes PENDIENTE y EN_PROCESO.
 */
public record MetricasReportesDTO(
        long total,
        long pendientes,
        long enProceso,
        long validados,
        long observados,
        BigDecimal kgValidados,
        BigDecimal kgPorRevisar
) {}
