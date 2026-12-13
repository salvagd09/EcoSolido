package com.DisenoProductos.EcoSolido.Integrations;

import com.DisenoProductos.EcoSolido.Models.DTOs.ComprobanteLeidoDTO;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class RespuestaComprobanteParserTest {

    @Test
    void leeJsonEnvueltoEnMarkdown() {
        String respuesta = """
                Aquí está el resultado:
                ```json
                {"esComprobante": true, "legible": true, "tipoComprobante": "BOLETA",
                 "rucEmisor": "20600000064", "serie": "B001", "numero": "00001234",
                 "fecha": "2026-12-10", "pesoKg": 25.5, "tipoResiduo": "CARTON"}
                ```
                """;
        ComprobanteLeidoDTO c = RespuestaComprobanteParser.parsear(respuesta);
        assertTrue(c.esComprobante());
        assertEquals("BOLETA", c.tipoComprobante());
        assertEquals("20600000064", c.rucEmisor());
        assertEquals("00001234", c.numero());
        assertEquals(LocalDate.of(2026, 12, 10), c.fecha());
        assertEquals(0, new BigDecimal("25.5").compareTo(c.pesoKg()));
        assertEquals("CARTON", c.tipoResiduo());
    }

    @Test
    void aceptaPesoComoTextoYFechaConBarras() {
        ComprobanteLeidoDTO c = RespuestaComprobanteParser.parsear(
                "{\"esComprobante\": true, \"pesoKg\": \"25,50 kg\", \"fecha\": \"10/12/2026\"}");
        assertEquals(0, new BigDecimal("25.50").compareTo(c.pesoKg()));
        assertEquals(LocalDate.of(2026, 12, 10), c.fecha());
    }

    @Test
    void camposNulosOVaciosQuedanEnNull() {
        ComprobanteLeidoDTO c = RespuestaComprobanteParser.parsear(
                "{\"esComprobante\": true, \"serie\": null, \"numero\": \"\", \"fecha\": \"no visible\", \"pesoKg\": null}");
        assertNull(c.serie());
        assertNull(c.numero());
        assertNull(c.fecha());
        assertNull(c.pesoKg());
    }

    @Test
    void sinJsonLanzaError() {
        assertThrows(IllegalArgumentException.class,
                () -> RespuestaComprobanteParser.parsear("Lo siento, no puedo ayudar con eso."));
    }
}
