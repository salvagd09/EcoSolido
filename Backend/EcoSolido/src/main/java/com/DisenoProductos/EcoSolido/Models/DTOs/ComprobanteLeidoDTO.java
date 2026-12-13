package com.DisenoProductos.EcoSolido.Models.DTOs;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Datos que la IA leyó en la foto del comprobante. Cualquier campo puede ser null
 * si no se pudo leer con claridad.
 */
public record ComprobanteLeidoDTO(
        boolean esComprobante,
        boolean legible,
        String tipoComprobante,   // BOLETA | FACTURA | LIQUIDACION
        String rucEmisor,
        String serie,
        String numero,
        LocalDate fecha,
        BigDecimal pesoKg,
        String tipoResiduo        // PAPEL | CARTON | PET | ... (valores de TipoResiduo)
) {}
