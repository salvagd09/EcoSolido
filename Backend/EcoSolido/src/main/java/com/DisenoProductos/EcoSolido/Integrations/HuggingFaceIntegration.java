package com.DisenoProductos.EcoSolido.Integrations;

import com.DisenoProductos.EcoSolido.Models.DTOs.ComprobanteLeidoDTO;
import com.DisenoProductos.EcoSolido.Models.DTOs.GenerarRecomendacionesRequest;
import com.DisenoProductos.EcoSolido.Services.HuggingFaceException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;

@Service
public class HuggingFaceIntegration {

    /*
     * Proveedor de IA con API compatible con OpenAI (/chat/completions): Google Gemini o Hugging Face.
     * Se cambia solo desde application.properties (URL, clave y modelos), sin tocar el código.
     */
    @Value("${ia.api.key}")
    private String apiKey;

    @Value("${ia.api.url}")
    private String apiUrl;

    /** Modelo que acepta imágenes (describir fotos y leer comprobantes). */
    @Value("${ia.modelo.vision}")
    private String modeloVision;

    /** Modelo para tareas de solo texto (títulos y recomendaciones). */
    @Value("${ia.modelo.texto}")
    private String modeloTexto;

    /**
     * Cuánto "piensa" el modelo antes de responder (Gemini 2.5 o superior). Vacío = no se envía,
     * necesario para proveedores que no lo aceptan (p. ej. Hugging Face).
     */
    @Value("${ia.reasoning-effort:}")
    private String reasoningEffort;

    private final WebClient webClient = WebClient.create();

    /** Arma el cuerpo de la petición; maxTokens y temperatura son opcionales (null = no se envían). */
    private Map<String, Object> cuerpo(String modelo, Object content, Integer maxTokens, Integer temperatura) {
        Map<String, Object> body = new java.util.HashMap<>();
        body.put("model", modelo);
        body.put("messages", List.of(Map.of("role", "user", "content", content)));
        if (maxTokens != null) body.put("max_tokens", maxTokens);
        if (temperatura != null) body.put("temperature", temperatura);
        if (reasoningEffort != null && !reasoningEffort.isBlank()) body.put("reasoning_effort", reasoningEffort);
        return body;
    }
    @Cacheable(value="descripciones",key = "#urlFotos.toString()")
    public String describirFotos(List<String> urlFotos) {
        try {
            List<Map<String, Object>> content = new ArrayList<>();

            content.add(Map.of(
                    "type", "text",
                    "text", "Describe estas imágenes en español en 2 oraciones como si fuera el reporte " +
                            "de una incidencia urbana. Si las imágenes son demasiado borrosas, pixeleadas o no " +
                            "puedes distinguir claramente su contenido, responde EXACTAMENTE con: " +
                            "'Lo siento, no pude ver muy bien las fotos por lo cual no puedo describirlas. " +
                            "¿Podrías volver a pasarlas o cambiar de fotos?'"
            ));

            for (String url : urlFotos) {
                byte[] imageBytes = webClient.get()
                        .uri(url)
                        .retrieve()
                        .bodyToMono(byte[].class)
                        .block();

                String base64 = Base64.getEncoder().encodeToString(imageBytes);
                String dataUri = "data:image/jpeg;base64," + base64;

                content.add(Map.of(
                        "type", "image_url",
                        "image_url", Map.of("url", dataUri)  // ← Data URI en lugar de URL
                ));
            }

            Map<String, Object> body = cuerpo(modeloVision, content, null, null);

            Map response = webClient.post()
                    .uri(apiUrl)
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(Map.class)
                    .timeout(Duration.ofSeconds(60))    // ← timeout agregado
                    .block();
            List<Map> choices = (List<Map>) response.get("choices");
            Map message = (Map) choices.get(0).get("message");
            return (String) message.get("content");

        }  catch (Exception e) {
            if (e instanceof org.springframework.web.reactive.function.client.WebClientResponseException wce) {
                System.err.println("Error IA: " + wce.getResponseBodyAsString());
            }
            throw new HuggingFaceException("No se pudo describir las fotos.", e);
        }
    }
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
     * Lanza HuggingFaceException si el servicio no responde o la respuesta no se entiende.
     */
    public ComprobanteLeidoDTO leerComprobante(List<String> urlFotos) {
        try {
            List<Map<String, Object>> content = new ArrayList<>();
            content.add(Map.of("type", "text", "text", PROMPT_COMPROBANTE));
            for (String url : urlFotos) {
                content.add(Map.of("type", "image_url", "image_url", Map.of("url", aDataUri(url))));
            }
            Map<String, Object> body = cuerpo(modeloVision, content, 4096, 0);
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
            throw new HuggingFaceException(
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

    @Cacheable(value="titulos",key="#descripcion")
    public String generarTitulo(String descripcion) {
        try {
            String prompt = "Genera un título corto y descriptivo (máximo 6 palabras) " +
                    "en español para una incidencia urbana con esta descripción: \"" +
                    descripcion + "\". Responde SOLO con el título, sin comillas ni explicaciones.";
            Map<String, Object> body = cuerpo(modeloTexto, prompt, 2048, null);

            Map response = webClient.post()
                    .uri(apiUrl)
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(Map.class)
                    .block();

            List<Map> choices = (List<Map>) response.get("choices");
            Map message = (Map) choices.get(0).get("message");
            return (String) message.get("content");

        }  catch (Exception e) {
            throw new HuggingFaceException("No se pudo generar el título.", e);
        }
    }
    public List<String> generarRecomendaciones(GenerarRecomendacionesRequest request){
        String contextoExtra = (request.getContexto() != null && !request.getContexto().isBlank())
                ? " Contexto adicional: " + request.getContexto() + "."
                : "";
        try{
            String prompt = "Genera exactamente 2 recomendaciones prácticas y diferentes " +
                    "para un ciudadano de Lima sobre cómo manejar correctamente residuos de tipo: '" +
                    request.getTipoMaterial() + "'." + contextoExtra +
                    " Responde SOLO con un JSON con este formato exacto, sin texto adicional: " +
                    "{\"recomendaciones\": [\"recomendacion1\", \"recomendacion2\"]}";
            Map<String, Object> body = cuerpo(modeloTexto, prompt, 4096, null);
            Map response = webClient.post()
                    .uri(apiUrl)
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(Map.class)
                    .block();
            List<Map> choices = (List<Map>) response.get("choices");
            Map message = (Map) choices.get(0).get("message");
            String contenido = (String) message.get("content");
            // Limpiar backticks y markdown que el modelo agrega
            String jsonLimpio = contenido
                    .replaceAll("```json", "")
                    .replaceAll("```", "")
                    .trim();
            // Extraer solo el JSON por si hay texto adicional
            int inicio = jsonLimpio.indexOf('{');
            int fin = jsonLimpio.lastIndexOf('}') + 1;
            if (inicio >= 0 && fin > inicio) {
                jsonLimpio = jsonLimpio.substring(inicio, fin);
            }
            ObjectMapper mapper = new ObjectMapper();
            Map<String, List<String>> resultado = mapper.readValue(jsonLimpio, Map.class);
            return resultado.get("recomendaciones");
        } catch (Exception e) {
            throw new HuggingFaceException("No se pudieron generar las recomendaciones.", e);
        }
    }
}
