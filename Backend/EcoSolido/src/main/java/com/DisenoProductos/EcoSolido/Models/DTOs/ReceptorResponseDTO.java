package com.DisenoProductos.EcoSolido.Models.DTOs;

import com.DisenoProductos.EcoSolido.Models.Entities.ReceptorEntity;

public record ReceptorResponseDTO(
        Integer id,
        String ruc,
        String razonSocial,
        String tipo,
        String direccion,
        String distrito,
        Double latitud,
        Double longitud
) {
    public static ReceptorResponseDTO desde(ReceptorEntity r) {
        return new ReceptorResponseDTO(r.getIdReceptor(), r.getRuc(), r.getRazonSocial(),
                r.getTipo().name(), r.getDireccion(), r.getDistrito(), r.getLatitud(), r.getLongitud());
    }
}
