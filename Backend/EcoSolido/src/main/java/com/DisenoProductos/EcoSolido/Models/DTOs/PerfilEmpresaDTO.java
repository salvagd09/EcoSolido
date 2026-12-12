package com.DisenoProductos.EcoSolido.Models.DTOs;

/** Datos de la empresa con sesión iniciada que necesita el formulario de reporte. */
public record PerfilEmpresaDTO(
        String razonSocial,
        String giro,
        boolean requiereDeclaracion
) {}
