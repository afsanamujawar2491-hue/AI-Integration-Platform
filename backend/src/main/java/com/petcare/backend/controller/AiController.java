package com.petcare.backend.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@RestController
@RequestMapping("/api/ai")
public class AiController {
    private final RestClient client;

    @Value("${app.frontend.url:http://localhost:5173}") private String frontendUrl;
    @Value("${ai.openai.api-key:}") private String openAiKey;
    @Value("${ai.nvidia.api-key:}") private String nvidiaKey;
    @Value("${ai.openrouter.api-key:}") private String openRouterKey;

    private static final Map<String, String> CHAT_URLS = Map.of(
        "openai", "https://api.openai.com/v1/chat/completions",
        "nvidia", "https://integrate.api.nvidia.com/v1/chat/completions",
        "openrouter", "https://openrouter.ai/api/v1/chat/completions"
    );
    private static final Map<String, String> MODEL_URLS = Map.of(
        "openai", "https://api.openai.com/v1/models",
        "nvidia", "https://integrate.api.nvidia.com/v1/models",
        "openrouter", "https://openrouter.ai/api/v1/models"
    );

    public AiController(RestClient.Builder builder) {
        this.client = builder.build();
    }

    @GetMapping("/models")
    public ResponseEntity<?> models(@RequestParam(defaultValue = "openrouter") String provider) {
        String key = apiKey(provider);
        if (key == null || key.isBlank()) return ResponseEntity.status(503).body(Map.of("error", provider.toUpperCase() + " API key is not configured in backend/.env"));
        try {
            Map<?, ?> result = client.get().uri(MODEL_URLS.get(provider))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + key)
                .header("HTTP-Referer", frontendUrl)
                .header("X-Title", "ModelHub")
                .retrieve().body(Map.class);
            List<?> raw = result == null || !(result.get("data") instanceof List<?> list) ? List.of() : list;
            List<Map<String, String>> models = raw.stream().filter(Map.class::isInstance).map(item -> {
                Map<?, ?> m = (Map<?, ?>) item;
                String id = String.valueOf(m.containsKey("id") ? m.get("id") : "");
                String name = String.valueOf(m.containsKey("name") ? m.get("name") : id);
                return Map.of("id", id, "name", name);
            }).filter(m -> !m.get("id").isBlank()).toList();
            return ResponseEntity.ok(Map.of("data", models));
        } catch (RestClientResponseException ex) {
            return ResponseEntity.status(ex.getStatusCode()).body(Map.of("error", providerError(ex)));
        } catch (Exception ex) {
            return ResponseEntity.status(502).body(Map.of("error", "Unable to reach " + provider + ". Check the API key and internet connection."));
        }
    }

    @PostMapping("/chat")
    public ResponseEntity<?> chat(@RequestBody Map<String, Object> request) {
        String provider = String.valueOf(request.getOrDefault("provider", "openrouter"));
        String model = String.valueOf(request.getOrDefault("model", ""));
        Object messages = request.get("messages");
        String key = apiKey(provider);
        if (!CHAT_URLS.containsKey(provider)) return ResponseEntity.badRequest().body(Map.of("error", "Unsupported AI provider"));
        if (key == null || key.isBlank()) return ResponseEntity.status(503).body(Map.of("error", provider.toUpperCase() + " API key is not configured in backend/.env"));
        if (model.isBlank()) return ResponseEntity.badRequest().body(Map.of("error", "Select a model first"));
        if (!(messages instanceof List<?> list) || list.isEmpty()) return ResponseEntity.badRequest().body(Map.of("error", "A question is required"));
        try {
            List<Map<String, String>> conversation = new java.util.ArrayList<>();
            conversation.add(Map.of("role", "system", "content", "You are a helpful general assistant. Give clear, practical information. Be careful with high-stakes topics and recommend qualified professional help when appropriate."));
            for (Object item : list) {
                if (item instanceof Map<?, ?> message && message.get("role") != null && message.get("content") != null) {
                    String role = String.valueOf(message.get("role"));
                    if (role.equals("user") || role.equals("assistant")) conversation.add(Map.of("role", role, "content", String.valueOf(message.get("content"))));
                }
            }
            Map<String, Object> payload = Map.of("model", model, "messages", conversation, "temperature", 0.5, "max_tokens", 900);
            Map<?, ?> result = client.post().uri(CHAT_URLS.get(provider)).contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + key)
                .header("HTTP-Referer", frontendUrl)
                .header("X-Title", "ModelHub")
                .body(payload).retrieve().body(Map.class);
            Object choices = result == null ? null : result.get("choices");
            if (choices instanceof List<?> choiceList && !choiceList.isEmpty() && choiceList.get(0) instanceof Map<?, ?> choice) {
                Object message = choice.get("message");
                if (message instanceof Map<?, ?> msg && msg.get("content") != null) return ResponseEntity.ok(Map.of("answer", msg.get("content")));
            }
            return ResponseEntity.ok(Map.of("answer", "No response returned by the provider."));
        } catch (RestClientResponseException ex) {
            return ResponseEntity.status(ex.getStatusCode()).body(Map.of("error", providerError(ex)));
        } catch (Exception ex) {
            return ResponseEntity.status(502).body(Map.of("error", "Unable to reach " + provider + ". Check the API key and internet connection."));
        }
    }

    private String apiKey(String provider) {
        return switch (provider) { case "openai" -> openAiKey; case "nvidia" -> nvidiaKey; case "openrouter" -> openRouterKey; default -> null; };
    }
    private String providerError(RestClientResponseException ex) {
        String body = ex.getResponseBodyAsString();
        return body == null || body.isBlank() ? "AI provider returned HTTP " + ex.getStatusCode().value() : body;
    }
}
