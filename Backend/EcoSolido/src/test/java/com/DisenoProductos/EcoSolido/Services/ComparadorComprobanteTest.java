package com.DisenoProductos.EcoSolido.Services;

import com.DisenoProductos.EcoSolido.Models.DTOs.ComprobanteLeidoDTO;
import com.DisenoProductos.EcoSolido.Models.DTOs.VerificacionIADTO;
import com.DisenoProductos.EcoSolido.Models.DTOs.VerificacionIADTO.EstadoCampo;
import com.DisenoProductos.EcoSolido.Models.DTOs.VerificacionIADTO.Resultado;
import com.DisenoProductos.EcoSolido.Models.Entities.ReceptorEntity;
import com.DisenoProductos.EcoSolido.Models.Entities.ReporteValorizacionEntity;
import com.DisenoProductos.EcoSolido.Models.States.TipoComprobante;
import com.DisenoProductos.EcoSolido.Models.States.TipoResiduo;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class ComparadorComprobanteTest {

    private static ReporteValorizacionEntity reporte() {
        ReceptorEntity receptor = new ReceptorEntity();
        receptor.setRuc("20600000064");
        ReporteValorizacionEntity r = new ReporteValorizacionEntity();
        r.setReceptor(receptor);
        r.setTipoComprobante(TipoComprobante.BOLETA);
        r.setSerie("B001");
        r.setNumero("1234");
        r.setFechaEntrega(LocalDate.of(2026, 12, 10));
        r.setPesoKg(new BigDecimal("25.50"));
        r.setTipoResiduo(TipoResiduo.CARTON);
        return r;
    }

    private static ComprobanteLeidoDTO leido(String ruc, String numero, String peso, String residuo) {
        return new ComprobanteLeidoDTO(true, true, "BOLETA", ruc, "B001", numero,
                LocalDate.of(2026, 12, 10), peso == null ? null : new BigDecimal(peso), residuo);
    }

    private static EstadoCampo estado(VerificacionIADTO v, String campo) {
        return v.campos().stream().filter(c -> c.campo().equals(campo)).findFirst().orElseThrow().estado();
    }

    @Test
    void todoCoincideConCerosALaIzquierdaYPesoDentroDeTolerancia() {
        VerificacionIADTO v = ComparadorComprobante.comparar(reporte(),
                leido("20600000064", "00001234", "25.8", "CARTON"));
        assertEquals(Resultado.COINCIDE, v.resultado());
        assertEquals(EstadoCampo.COINCIDE, estado(v, "Número"));
        assertEquals(EstadoCampo.COINCIDE, estado(v, "Peso"));
        assertTrue(v.campos().stream().allMatch(c -> c.estado() == EstadoCampo.COINCIDE));
    }

    @Test
    void pesoMuyDistintoPideRevisar() {
        VerificacionIADTO v = ComparadorComprobante.comparar(reporte(),
                leido("20600000064", "1234", "2.55", "CARTON"));
        assertEquals(Resultado.REVISAR, v.resultado());
        assertEquals(EstadoCampo.NO_COINCIDE, estado(v, "Peso"));
        assertTrue(v.resumen().contains("1 dato no coincide"));
    }

    @Test
    void rucDeOtroEmisorPideRevisar() {
        VerificacionIADTO v = ComparadorComprobante.comparar(reporte(),
                leido("20-60000007-2", "1234", "25.5", "CARTON"));
        assertEquals(Resultado.REVISAR, v.resultado());
        assertEquals(EstadoCampo.NO_COINCIDE, estado(v, "RUC receptor"));
    }

    @Test
    void datosNoEncontradosNoCuentanComoError() {
        VerificacionIADTO v = ComparadorComprobante.comparar(reporte(),
                leido(null, "1234", null, null));
        assertEquals(Resultado.COINCIDE, v.resultado());
        assertEquals(EstadoCampo.NO_ENCONTRADO, estado(v, "Peso"));
        assertTrue(v.resumen().contains("no se encontraron"));
    }

    @Test
    void imagenQueNoEsComprobante() {
        ComprobanteLeidoDTO nada = new ComprobanteLeidoDTO(false, true, null, null, null, null, null, null, null);
        VerificacionIADTO v = ComparadorComprobante.comparar(reporte(), nada);
        assertEquals(Resultado.NO_ES_COMPROBANTE, v.resultado());
        assertTrue(v.campos().isEmpty());
    }

    @Test
    void sinNingunDatoLeidoEsIlegible() {
        ComprobanteLeidoDTO vacio = new ComprobanteLeidoDTO(true, false, null, null, null, null, null, null, null);
        assertEquals(Resultado.ILEGIBLE, ComparadorComprobante.comparar(reporte(), vacio).resultado());
    }

    @Test
    void residuoDesconocidoNoCoincide() {
        VerificacionIADTO v = ComparadorComprobante.comparar(reporte(),
                leido("20600000064", "1234", "25.5", "ASERRIN"));
        assertEquals(EstadoCampo.NO_COINCIDE, estado(v, "Residuo"));
    }
}
