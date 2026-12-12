package com.DisenoProductos.EcoSolido.Models.Entities;

import jakarta.persistence.*;

@Entity
@Table(name = "reporte_foto")
public class ReporteFotoEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_foto")
    private Integer idFoto;

    @Column(name = "url_foto", length = 500, nullable = false)
    private String urlFoto;

    @Column(name = "public_id", length = 200)
    private String publicId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_reporte", nullable = false)
    private ReporteValorizacionEntity reporte;

    public ReporteFotoEntity() {}

    public ReporteFotoEntity(String urlFoto, String publicId) {
        this.urlFoto = urlFoto;
        this.publicId = publicId;
    }

    public Integer getIdFoto() { return idFoto; }
    public void setIdFoto(Integer idFoto) { this.idFoto = idFoto; }
    public String getUrlFoto() { return urlFoto; }
    public void setUrlFoto(String urlFoto) { this.urlFoto = urlFoto; }
    public String getPublicId() { return publicId; }
    public void setPublicId(String publicId) { this.publicId = publicId; }
    public ReporteValorizacionEntity getReporte() { return reporte; }
    public void setReporte(ReporteValorizacionEntity reporte) { this.reporte = reporte; }
}
