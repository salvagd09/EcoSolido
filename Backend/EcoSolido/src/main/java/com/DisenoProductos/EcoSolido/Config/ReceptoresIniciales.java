package com.DisenoProductos.EcoSolido.Config;

import com.DisenoProductos.EcoSolido.Models.Entities.ReceptorEntity;
import com.DisenoProductos.EcoSolido.Models.States.TipoReceptor;
import com.DisenoProductos.EcoSolido.Repositories.ReceptorRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Carga receptores de prueba si la tabla está vacía (no hay pantalla de catálogo todavía).
 * Datos ficticios: los RUC tienen dígito verificador válido pero no son empresas reales.
 */
@Component
@Order(1) // antes que DatosDemo, que usa estos receptores
public class ReceptoresIniciales implements CommandLineRunner {
    private final ReceptorRepository receptorRepository;

    public ReceptoresIniciales(ReceptorRepository receptorRepository) {
        this.receptorRepository = receptorRepository;
    }

    @Override
    public void run(String... args) {
        if (receptorRepository.count() > 0) return;
        receptorRepository.save(crear("20600000064", "ASOCIACION DE RECICLADORES DEMO CARABAYLLO",
                TipoReceptor.ASOCIACION_RECICLADORES, "AV. TUPAC AMARU KM 18", "CARABAYLLO", -11.8650, -77.0350));
        receptorRepository.save(crear("20600000072", "EO-RS DEMO NORTE S.A.C.",
                TipoReceptor.EO_RS, "AV. UNIVERSITARIA 9000", "CARABAYLLO", -11.8900, -77.0450));
    }

    private ReceptorEntity crear(String ruc, String razonSocial, TipoReceptor tipo, String direccion,
                                 String distrito, double latitud, double longitud) {
        ReceptorEntity r = new ReceptorEntity();
        r.setRuc(ruc);
        r.setRazonSocial(razonSocial);
        r.setTipo(tipo);
        r.setDireccion(direccion);
        r.setDistrito(distrito);
        r.setLatitud(latitud);
        r.setLongitud(longitud);
        r.setActivo(true);
        return r;
    }
}
