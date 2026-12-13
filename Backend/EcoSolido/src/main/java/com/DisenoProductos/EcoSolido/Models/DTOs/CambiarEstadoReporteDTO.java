package com.DisenoProductos.EcoSolido.Models.DTOs;

import com.DisenoProductos.EcoSolido.Models.States.ReporteEstados;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Cuerpo de PATCH /reportes/{id}/estado. El motivo solo se usa (y es obligatorio) al OBSERVAR. */
public record CambiarEstadoReporteDTO(
        @NotNull(message = "Indique el nuevo estado")
        ReporteEstados estado,

        @Size(max = 300, message = "El motivo admite hasta 300 caracteres")
        String motivo
) {}
