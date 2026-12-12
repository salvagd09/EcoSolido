package com.DisenoProductos.EcoSolido.Models.DTOs;

import java.math.BigDecimal;

/**
 * Resumen de los reportes de una empresa para "Seguimiento de Reportes".
 * Solo kgValidados cuenta para la meta del Programa RECICLA.
 */
public record MetricasReportesDTO(
        long total,
        long pendientes,
        long validados,
        long observados,
        BigDecimal kgValidados,
        BigDecimal kgPendientes
) {}
