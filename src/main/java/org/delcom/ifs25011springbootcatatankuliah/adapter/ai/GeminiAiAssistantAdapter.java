package org.delcom.ifs25011springbootcatatankuliah.adapter.ai;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.delcom.ifs25011springbootcatatankuliah.domain.exception.DomainException;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.AiRequest;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.AiAssistantPort;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class GeminiAiAssistantAdapter implements AiAssistantPort {

    private final String apiKey;
    private final String model;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public GeminiAiAssistantAdapter(String apiKey, String model, ObjectMapper objectMapper) {
        this.apiKey = apiKey != null ? apiKey.trim() : "";
        this.model = (model == null || model.isBlank()) ? "gemini-2.5-flash" : model.trim();
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
    }

    @Override
    public String generate(AiRequest request) {
        if (apiKey.isEmpty() || "MY_GEMINI_API_KEY".equals(apiKey)) {
            throw new DomainException(
                    "Asisten AI belum aktif: isi GEMINI_API_KEY pada file .env lalu jalankan ulang aplikasi.");
        }

        List<Map<String, Object>> parts = new ArrayList<>();
        if (request.hasImage()) {
            parts.add(Map.of(
                    "inlineData", Map.of(
                            "mimeType", request.imageMimeType() != null ? request.imageMimeType() : "image/jpeg",
                            "data", Base64.getEncoder().encodeToString(request.imageBytes())
                    )
            ));
        }
        parts.add(Map.of("text", GeminiPromptBuilder.buildUserPrompt(request)));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("systemInstruction", Map.of("parts", List.of(Map.of("text", GeminiPromptBuilder.systemInstruction()))));
        body.put("contents", List.of(Map.of("role", "user", "parts", parts)));
        body.put("generationConfig", Map.of("temperature", 0.4, "maxOutputTokens", 8192));

        try {
            String requestJson = objectMapper.writeValueAsString(body);
            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create("https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent"))
                    .timeout(Duration.ofSeconds(90))
                    .header("Content-Type", "application/json")
                    .header("x-goog-api-key", apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(requestJson))
                    .build();

            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw GeminiErrorMapper.fromHttp(response.statusCode(), response.body());
            }
            return extractText(objectMapper.readTree(response.body()));
        } catch (DomainException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new DomainException("Permintaan ke Gemini AI dibatalkan.", e);
        } catch (HttpTimeoutException e) {
            throw new DomainException("Gemini AI terlalu lama merespons (timeout). Silakan coba lagi.", e);
        } catch (IOException e) {
            throw new DomainException("Tidak dapat terhubung ke Gemini AI. Periksa koneksi internet Anda.", e);
        } catch (RuntimeException e) {
            throw new DomainException("Respons Gemini AI tidak dapat dibaca. Silakan coba lagi.", e);
        }
    }

    private String extractText(JsonNode root) {
        String blockReason = root.path("promptFeedback").path("blockReason").asText("");
        if (!blockReason.isEmpty()) {
            throw new DomainException("Materi ditolak oleh filter keamanan AI. Coba materi lain atau ubah isinya.");
        }
        JsonNode parts = root.path("candidates").path(0).path("content").path("parts");
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < parts.size(); i++) {
            text.append(parts.path(i).path("text").asText(""));
        }
        String result = text.toString().trim();
        if (result.isEmpty()) {
            throw new DomainException("AI tidak mengembalikan jawaban. Silakan coba lagi.");
        }
        return result;
    }
}
