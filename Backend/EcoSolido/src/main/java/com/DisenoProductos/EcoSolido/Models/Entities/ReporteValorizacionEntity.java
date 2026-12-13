package com.DisenoProductos.EcoSolido.Models.Entities;

import com.DisenoProductos.EcoSolido.Models.States.ReporteEstados;
import com.DisenoProductos.EcoSolido.Models.States.TipoComprobante;
import com.DisenoProductos.EcoSolido.Models.States.TipoResiduo;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Una entrega de residuos inorgánicos de una empresa a un receptor autorizado. */
@Entity
@Table(name = "reporte_valorizacion",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_reporte_comprobante",
                columnNames = {"id_receptor", "tipo_comprobante", "serie", "numero"}))
public class ReporteValorizacionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_reporte")
    private Integer idReporte;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_empresa", nullable = false)
    private UsuarioEntity empresa;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_receptor", nullable = false)
    private ReceptorEntity receptor;

    @Column(name = "fecha_entrega", nullable = false)
    private LocalDate fechaEntrega;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "tipo_residuo", length = 30, nullable = false)
    private TipoResiduo tipoResiduo;

    @Column(name = "peso_kg", precision = 10, scale = 2, nullable = false)
    private BigDecimal pesoKg;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "tipo_comprobante", length = 20, nullable = false)
    private TipoComprobante tipoComprobante;

    @Column(name = "serie", length = 4, nullable = false)
    private String serie;

    @Column(name = "numero", length = 8, nullable = false)
    private String numero;

    @Column(name = "observaciones", length = 300)
    private String observaciones;

    @Column(name = "declara_no_proceso", nullable = false)
    private boolean declaraNoProceso = false;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "estado", length = 20, nullable = false)
    private ReporteEstados estado = ReporteEstados.PENDIENTE;

    @Column(name = "motivo_observacion", length = 300)
    private String motivoObservacion;

    /** Puntos que recibió la empresa cuando el ADMIN validó el reporte (null mientras no esté VALIDADO). */
    @Column(name = "puntos_otorgados")
    private Integer puntosOtorgados;

    @Column(name = "fecha_registro", nullable = false)
    private LocalDateTime fechaRegistro = LocalDateTime.now();

    @OneToMany(mappedBy = "reporte", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<ReporteFotoEntity> fotos = new ArrayList<>();

    public void agregarFoto(ReporteFotoEntity foto) {
        foto.setReporte(this);
        fotos.add(foto);
    }

    public Integer getIdReporte() { return idReporte; }
    public void setIdReporte(Integer idReporte) { this.idReporte = idReporte; }
    public UsuarioEntity getEmpresa() { return empresa; }
    public void setEmpresa(UsuarioEntity empresa) { this.empresa = empresa; }
    public ReceptorEntity getReceptor() { return receptor; }
    public void setReceptor(ReceptorEntity receptor) { this.receptor = receptor; }
    public LocalDate getFechaEntrega() { return fechaEntrega; }
    public void setFechaEntrega(LocalDate fechaEntrega) { this.fechaEntrega = fechaEntrega; }
    public TipoResiduo getTipoResiduo() { return tipoResiduo; }
    public void setTipoResiduo(TipoResiduo tipoResiduo) { this.tipoResiduo = tipoResiduo; }
    public BigDecimal getPesoKg() { return pesoKg; }
    public void setPesoKg(BigDecimal pesoKg) { this.pesoKg = pesoKg; }
    public TipoComprobante getTipoComprobante() { return tipoComprobante; }
    public void setTipoComprobante(TipoComprobante tipoComprobante) { this.tipoComprobante = tipoComprobante; }
    public String getSerie() { return serie; }
    public void setSerie(String serie) { this.serie = serie; }
    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }
    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
    public boolean isDeclaraNoProceso() { return declaraNoProceso; }
    public void setDeclaraNoProceso(boolean declaraNoProceso) { this.declaraNoProceso = declaraNoProceso; }
    public ReporteEstados getEstado() { return estado; }
    public void setEstado(ReporteEstados estado) { this.estado = estado; }
    public String getMotivoObservacion() { return motivoObservacion; }
    public void setMotivoObservacion(String motivoObservacion) { this.motivoObservacion = motivoObservacion; }
    public Integer getPuntosOtorgados() { return puntosOtorgados; }
    public void setPuntosOtorgados(Integer puntosOtorgados) { this.puntosOtorgados = puntosOtorgados; }
    public LocalDateTime getFechaRegistro() { return fechaRegistro; }
    public void setFechaRegistro(LocalDateTime fechaRegistro) { this.fechaRegistro = fechaRegistro; }
    public List<ReporteFotoEntity> getFotos() { return fotos; }
    public void setFotos(List<ReporteFotoEntity> fotos) { this.fotos = fotos; }
}
