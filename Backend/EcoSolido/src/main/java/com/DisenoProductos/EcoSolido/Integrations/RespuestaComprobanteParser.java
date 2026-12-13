package com.DisenoProductos.EcoSolido.Integrations;

import com.DisenoProductos.EcoSolido.Models.DTOs.ComprobanteLeidoDTO;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Convierte el texto que devuelve el modelo en un ComprobanteLeidoDTO.
 * Es tolerante: el modelo puede envolver el JSON en ```json, escribir el peso como
 * "25,5 kg" o la fecha como "10/12/2026". Lo que no se entienda queda en null.
 */
public final class RespuestaComprobanteParser {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Pattern NUMERO = Pattern.compile("\\d+(?:[.,]\\d+)?");
    private static final List<DateTimeFormatter> FORMATOS_FECHA = List.of(
            DateTimeFormatter.ISO_LOCAL_DATE,
            DateTimeFormatter.ofPattern("d/M/yyyy"),
            DateTimeFormatter.ofPattern("d-M-yyyy"));

    private RespuestaComprobanteParser() {}

    public static ComprobanteLeidoDTO parsear(String contenido) {
        if (contenido == null) {
            throw new IllegalArgumentException("Respuesta vacía del modelo");
        }
        String json = contenido.replace("```json", "").replace("```", "").trim();
        int inicio = json.indexOf('{');
        int fin = json.lastIndexOf('}');
        if (inicio < 0 || fin <= inicio) {
            throw new IllegalArgumentException("La respuesta del modelo no contiene JSON: " + contenido);
        }
        JsonNode n;
        try {
            n = MAPPER.readTree(json.substring(inicio, fin + 1));
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("JSON inválido en la respuesta del modelo", e);
        }
        return new ComprobanteLeidoDTO(
                n.path("esComprobante").asBoolean(false),
                n.path("legible").asBoolean(true),
                texto(n, "tipoComprobante"),
                texto(n, "rucEmisor"),
                texto(n, "serie"),
                texto(n, "numero"),
                fecha(texto(n, "fecha")),
                peso(n.get("pesoKg")),
                texto(n, "tipoResiduo"));
    }

    private static String texto(JsonNode n, String campo) {
        JsonNode v = n.get(campo);
        if (v == null || v.isNull()) return null;
        String s = v.asText().trim();
        return s.isEmpty() || s.equalsIgnoreCase("null") ? null : s;
    }

    private static LocalDate fecha(String s) {
        if (s == null) return null;
        for (DateTimeFormatter f : FORMATOS_FECHA) {
            try {
                return LocalDate.parse(s, f);
            } catch (Exception ignored) {
                // probar el siguiente formato
            }
        }
        return null;
    }

    private static BigDecimal peso(JsonNode v) {
        if (v == null || v.isNull()) return null;
        if (v.isNumber()) return v.decimalValue();
        Matcher m = NUMERO.matcher(v.asText());
        return m.find() ? new BigDecimal(m.group().replace(',', '.')) : null;
    }
}
