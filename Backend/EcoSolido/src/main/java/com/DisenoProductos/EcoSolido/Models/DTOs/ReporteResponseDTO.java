package com.DisenoProductos.EcoSolido.Models.DTOs;

import com.DisenoProductos.EcoSolido.Models.Entities.ReporteFotoEntity;
import com.DisenoProductos.EcoSolido.Models.Entities.ReporteValorizacionEntity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record ReporteResponseDTO(
        Integer idReporte,
        String empresaRazonSocial,
        String empresaRuc,
        LocalDate fechaEntrega,
        String tipoResiduo,
        String tipoResiduoEtiqueta,
        BigDecimal pesoKg,
        Integer receptorId,
        String receptorRazonSocial,
        String tipoComprobante,
        String comprobante,          // ej.: "B001-1234"
        String observaciones,
        boolean declaraNoProceso,
        String estado,
        String motivoObservacion,
        Integer puntosOtorgados,     // solo cuando está VALIDADO
        int puntosEstimados,         // lo que vale el reporte si se valida
        LocalDateTime fechaRegistro,
        List<String> urlsFotos
) {
    public static ReporteResponseDTO desde(ReporteValorizacionEntity r) {
        return new ReporteResponseDTO(
                r.getIdReporte(),
                r.getEmpresa().getRazonSocial(),
                r.getEmpresa().getRuc(),
                r.getFechaEntrega(),
                r.getTipoResiduo().name(),
                r.getTipoResiduo().getEtiqueta(),
                r.getPesoKg(),
                r.getReceptor().getIdReceptor(),
                r.getReceptor().getRazonSocial(),
                r.getTipoComprobante().name(),
                r.getSerie() + "-" + r.getNumero(),
                r.getObservaciones(),
                r.isDeclaraNoProceso(),
                r.getEstado().name(),
                r.getMotivoObservacion(),
                r.getPuntosOtorgados(),
                r.getTipoResiduo().calcularPuntos(r.getPesoKg()),
                r.getFechaRegistro(),
                r.getFotos().stream().map(ReporteFotoEntity::getUrlFoto).toList()
        );
    }
}
