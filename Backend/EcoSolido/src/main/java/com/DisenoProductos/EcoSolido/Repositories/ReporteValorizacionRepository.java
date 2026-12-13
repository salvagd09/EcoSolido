package com.DisenoProductos.EcoSolido.Repositories;

import com.DisenoProductos.EcoSolido.Models.Entities.ReporteValorizacionEntity;
import com.DisenoProductos.EcoSolido.Models.States.TipoComprobante;
import org.springframework.data.jpa.repository.EntityGraph;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ReporteValorizacionRepository extends JpaRepository<ReporteValorizacionEntity, Integer> {
    boolean existsByReceptor_IdReceptorAndTipoComprobanteAndSerieAndNumero(
            Integer idReceptor, TipoComprobante tipoComprobante, String serie, String numero);

    /** Reportes de una empresa, del más reciente al más antiguo, con receptor y fotos ya cargados. */
    @EntityGraph(attributePaths = {"empresa", "receptor", "fotos"})
    List<ReporteValorizacionEntity> findByEmpresa_NombreUsuarioOrderByFechaRegistroDescIdReporteDesc(String nombreUsuario);

    /** Todos los reportes (vista del ADMIN), del más reciente al más antiguo. */
    @EntityGraph(attributePaths = {"empresa", "receptor", "fotos"})
    List<ReporteValorizacionEntity> findAllByOrderByFechaRegistroDescIdReporteDesc();

    /** Un reporte con su receptor y fotos ya cargados (para usarlo fuera de una transacción). */
    @EntityGraph(attributePaths = {"receptor", "fotos"})
    Optional<ReporteValorizacionEntity> findConDetalleByIdReporte(Integer idReporte);

    /** Bloquea la fila mientras el ADMIN cambia el estado (evita validar dos veces el mismo reporte). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM ReporteValorizacionEntity r WHERE r.idReporte = :idReporte")
    Optional<ReporteValorizacionEntity> buscarParaActualizar(@Param("idReporte") Integer idReporte);

    /** Por cada estado: [estado, cantidad de reportes, kg sumados]. */
    @Query("""
            SELECT r.estado, COUNT(r), COALESCE(SUM(r.pesoKg), 0)
            FROM ReporteValorizacionEntity r
            WHERE r.empresa.nombreUsuario = :nombreUsuario
            GROUP BY r.estado
            """)
    List<Object[]> resumirPorEstado(@Param("nombreUsuario") String nombreUsuario);
}
