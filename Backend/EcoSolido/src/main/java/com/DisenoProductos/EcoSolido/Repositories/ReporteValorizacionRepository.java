package com.DisenoProductos.EcoSolido.Repositories;

import com.DisenoProductos.EcoSolido.Models.Entities.ReporteValorizacionEntity;
import com.DisenoProductos.EcoSolido.Models.States.TipoComprobante;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReporteValorizacionRepository extends JpaRepository<ReporteValorizacionEntity, Integer> {
    boolean existsByReceptor_IdReceptorAndTipoComprobanteAndSerieAndNumero(
            Integer idReceptor, TipoComprobante tipoComprobante, String serie, String numero);

    /** Reportes de una empresa, del más reciente al más antiguo, con receptor y fotos ya cargados. */
    @EntityGraph(attributePaths = {"empresa", "receptor", "fotos"})
    List<ReporteValorizacionEntity> findByEmpresa_NombreUsuarioOrderByFechaRegistroDescIdReporteDesc(String nombreUsuario);

    /** Todos los reportes (vista del ADMIN), del más reciente al más antiguo. */
    @EntityGraph(attributePaths = {"empresa", "receptor", "fotos"})
    List<ReporteValorizacionEntity> findAllByOrderByFechaRegistroDescIdReporteDesc();

    /** Por cada estado: [estado, cantidad de reportes, kg sumados]. */
    @Query("""
            SELECT r.estado, COUNT(r), COALESCE(SUM(r.pesoKg), 0)
            FROM ReporteValorizacionEntity r
            WHERE r.empresa.nombreUsuario = :nombreUsuario
            GROUP BY r.estado
            """)
    List<Object[]> resumirPorEstado(@Param("nombreUsuario") String nombreUsuario);
}
