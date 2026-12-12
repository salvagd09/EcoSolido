package com.DisenoProductos.EcoSolido.Repositories;

import com.DisenoProductos.EcoSolido.Models.Entities.ReporteValorizacionEntity;
import com.DisenoProductos.EcoSolido.Models.States.TipoComprobante;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReporteValorizacionRepository extends JpaRepository<ReporteValorizacionEntity, Integer> {
    boolean existsByReceptor_IdReceptorAndTipoComprobanteAndSerieAndNumero(
            Integer idReceptor, TipoComprobante tipoComprobante, String serie, String numero);
}
