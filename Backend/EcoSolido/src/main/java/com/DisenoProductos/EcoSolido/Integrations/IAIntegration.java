package com.DisenoProductos.EcoSolido.Integrations;

import com.DisenoProductos.EcoSolido.Models.DTOs.ComprobanteLeidoDTO;
import com.DisenoProductos.EcoSolido.Services.IAException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * IA que lee la foto del comprobante de un reporte de valorización.
 * Usa una API compatible con OpenAI (/chat/completions): Google Gemini por defecto u otro proveedor
 * (p. ej. Hugging Face) cambiando solo application.properties (URL, clave y modelo).
 */
@Service
public class IAIntegration {

    @Value("${ia.api.key}")
    private String apiKey;

    @Value("${ia.api.url}")
    private String apiUrl;

    /** Modelo que acepta imágenes. */
    @Value("${ia.modelo}")
    private String modelo;

    /**
     * Cuánto "piensa" el modelo antes de responder (Gemini 2.5 o superior). Vacío = no se envía,
     * necesario para proveedores que no lo aceptan (p. ej. Hugging Face).
     */
    @Value("${ia.reasoning-effort:}")
    private String reasoningEffort;

    private final WebClient webClient = WebClient.create();

    private static final String PROMPT_COMPROBANTE =
            "Eres un asistente que revisa comprobantes de pago peruanos (boleta de venta, factura o " +
            "liquidación de compra) emitidos por asociaciones de recicladores o empresas operadoras de " +
            "residuos sólidos por la entrega de residuos reciclables. Analiza la(s) imagen(es) y responde " +
            "SOLO con un JSON con este formato exacto, sin texto adicional:\n" +
            "{\"esComprobante\": true o false, \"legible\": true o false, " +
            "\"tipoComprobante\": \"BOLETA\" | \"FACTURA\" | \"LIQUIDACION\" | null, " +
            "\"rucEmisor\": \"11 dígitos\" o null, \"serie\": \"ej. B001\" o null, " +
            "\"numero\": \"solo dígitos\" o null, \"fecha\": \"AAAA-MM-DD\" o null, " +
            "\"pesoKg\": número o null, \"tipoResiduo\": \"PAPEL\" | \"CARTON\" | \"PET\" | " +
            "\"PLASTICO_DURO\" | \"VIDRIO\" | \"METAL_ENVASES\" | \"TETRAPAK\" | null}\n" +
            "Reglas: esComprobante es false si la imagen no es un comprobante de pago. legible es false " +
            "si la imagen está tan borrosa que no se pueden leer los datos. Usa null en cualquier dato que " +
            "no se lea con claridad: NO inventes datos. rucEmisor es el RUC de quien emite el comprobante " +
            "(no el del cliente). pesoKg es el peso total del residuo en kilogramos (convierte si está en " +
            "toneladas o gramos). Si hay varios residuos, usa el de mayor peso en tipoResiduo.";

    /**
     * Lee con IA los datos del comprobante de un reporte (para ayudar al ADMIN a validarlo).
     * Lanza IAException si el servicio no responde o la respuesta no se entiende.
     */
    public ComprobanteLeidoDTO leerComprobante(List<String> urlFotos) {
        try {
            List<Map<String, Object>> content = new ArrayList<>();
            content.add(Map.of("type", "text", "text", PROMPT_COMPROBANTE));
            for (String url : urlFotos) {
                content.add(Map.of("type", "image_url", "image_url", Map.of("url", aDataUri(url))));
            }
            Map<String, Object> body = new HashMap<>();
            body.put("model", modelo);
            body.put("messages", List.of(Map.of("role", "user", "content", content)));
            body.put("temperature", 0);
            // Margen amplio: los modelos que "piensan" gastan tokens antes de responder
            body.put("max_tokens", 4096);
            if (reasoningEffort != null && !reasoningEffort.isBlank()) {
                body.put("reasoning_effort", reasoningEffort);
            }
            Map response = webClient.post()
                    .uri(apiUrl)
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(Map.class)
                    .timeout(Duration.ofSeconds(60))
                    .block();
            List<Map> choices = (List<Map>) response.get("choices");
            Map message = (Map) choices.get(0).get("message");
            return RespuestaComprobanteParser.parsear((String) message.get("content"));
        } catch (Exception e) {
            if (e instanceof WebClientResponseException wce) {
                System.err.println("Error IA: " + wce.getResponseBodyAsString());
            }
            throw new IAException(
                    "No se pudo verificar el comprobante con IA en este momento. Revise la foto manualmente.", e);
        }
    }

    /** Descarga la imagen y la convierte en data URI (el modelo no siempre puede abrir URLs externas). */
    private String aDataUri(String url) {
        byte[] bytes = webClient.get().uri(url).retrieve().bodyToMono(byte[].class)
                .timeout(Duration.ofSeconds(20)).block();
        boolean esPng = bytes != null && bytes.length > 4 && (bytes[0] & 0xFF) == 0x89 && bytes[1] == 'P';
        return "data:image/" + (esPng ? "png" : "jpeg") + ";base64," + Base64.getEncoder().encodeToString(bytes);
    }
}
