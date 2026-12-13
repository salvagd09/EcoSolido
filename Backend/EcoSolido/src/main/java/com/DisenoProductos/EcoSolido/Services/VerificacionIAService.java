package com.DisenoProductos.EcoSolido.Services;

import com.DisenoProductos.EcoSolido.Integrations.HuggingFaceIntegration;
import com.DisenoProductos.EcoSolido.Models.DTOs.ComprobanteLeidoDTO;
import com.DisenoProductos.EcoSolido.Models.DTOs.VerificacionIADTO;
import com.DisenoProductos.EcoSolido.Models.Entities.ReporteFotoEntity;
import com.DisenoProductos.EcoSolido.Models.Entities.ReporteValorizacionEntity;
import com.DisenoProductos.EcoSolido.Repositories.ReporteValorizacionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Verificación con IA del comprobante de un reporte. El resultado se guarda en caché
 * por reporte: las fotos y los datos declarados no cambian, así que no hace falta
 * volver a consultar (y gastar cuota de) Hugging Face. Si la IA falla no se guarda nada.
 */
@Service
public class VerificacionIAService {
    private static final Logger log = LoggerFactory.getLogger(VerificacionIAService.class);

    private final ReporteValorizacionRepository reporteRepository;
    private final HuggingFaceIntegration huggingFace;

    public VerificacionIAService(ReporteValorizacionRepository reporteRepository, HuggingFaceIntegration huggingFace) {
        this.reporteRepository = reporteRepository;
        this.huggingFace = huggingFace;
    }

    @Cacheable(value = "verificacionesIA", key = "#idReporte")
    public VerificacionIADTO verificar(Integer idReporte) {
        // Se carga sin mantener una transacción abierta mientras se espera a la IA
        ReporteValorizacionEntity reporte = reporteRepository.findConDetalleByIdReporte(idReporte)
                .orElseThrow(() -> new ReporteNoEncontradoException("No existe el reporte " + idReporte));
        List<String> urls = reporte.getFotos().stream().map(ReporteFotoEntity::getUrlFoto).toList();
        if (urls.isEmpty()) {
            throw new ReporteInvalidoException("El reporte no tiene fotos para verificar");
        }
        ComprobanteLeidoDTO leido = huggingFace.leerComprobante(urls);
        VerificacionIADTO resultado = ComparadorComprobante.comparar(reporte, leido);
        log.info("Verificación IA del reporte {}: {}", idReporte, resultado.resultado());
        return resultado;
    }
}
