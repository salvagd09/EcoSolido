package com.DisenoProductos.EcoSolido.Models.DTOs;

import com.DisenoProductos.EcoSolido.Models.States.TipoComprobante;
import com.DisenoProductos.EcoSolido.Models.States.TipoResiduo;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Datos que envía el formulario "Registrar entrega de residuos". */
public class ReporteRequestDTO {
    @NotNull(message = "Indique la fecha de entrega")
    @PastOrPresent(message = "La fecha de entrega no puede ser futura")
    private LocalDate fechaEntrega;

    @NotNull(message = "Seleccione el tipo de residuo")
    private TipoResiduo tipoResiduo;

    @NotNull(message = "Ingrese el peso en kg")
    @DecimalMin(value = "0.01", message = "El peso debe ser mayor a 0 kg")
    @DecimalMax(value = "50000", message = "El peso no puede superar los 50 000 kg por reporte")
    @Digits(integer = 8, fraction = 2, message = "El peso admite hasta 2 decimales")
    private BigDecimal pesoKg;

    @NotNull(message = "Seleccione el receptor")
    private Integer receptorId;

    @NotNull(message = "Seleccione el tipo de comprobante")
    private TipoComprobante tipoComprobante;

    @NotBlank(message = "Ingrese la serie del comprobante")
    @Pattern(regexp = "^[A-Za-z0-9]{4}$", message = "La serie debe tener 4 caracteres (ej.: B001)")
    private String serie;

    @NotBlank(message = "Ingrese el número del comprobante")
    @Pattern(regexp = "^\\d{1,8}$", message = "El número debe tener hasta 8 dígitos")
    private String numero;

    @Size(max = 300, message = "Las observaciones admiten hasta 300 caracteres")
    private String observaciones;

    private boolean declaraNoProceso;

    public LocalDate getFechaEntrega() { return fechaEntrega; }
    public void setFechaEntrega(LocalDate fechaEntrega) { this.fechaEntrega = fechaEntrega; }
    public TipoResiduo getTipoResiduo() { return tipoResiduo; }
    public void setTipoResiduo(TipoResiduo tipoResiduo) { this.tipoResiduo = tipoResiduo; }
    public BigDecimal getPesoKg() { return pesoKg; }
    public void setPesoKg(BigDecimal pesoKg) { this.pesoKg = pesoKg; }
    public Integer getReceptorId() { return receptorId; }
    public void setReceptorId(Integer receptorId) { this.receptorId = receptorId; }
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
}
