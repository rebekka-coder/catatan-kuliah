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

public class OpenAiAssistantAdapter implements AiAssistantPort {

    private static final String CONTENT = "content";

    private final String endpoint;
    private final String apiKey;
    private final String model;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public OpenAiAssistantAdapter(String endpoint, String apiKey, String model, ObjectMapper objectMapper) {
        this(endpoint, apiKey, model, HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build(), objectMapper);
    }

    public OpenAiAssistantAdapter(
            String endpoint,
            String apiKey,
            String model,
            HttpClient httpClient,
            ObjectMapper objectMapper
    ) {
        this.endpoint = endpoint == null ? "" : stripTrailingSlashes(endpoint.trim());
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = model == null || model.isBlank() ? "gpt-4o-mini" : model.trim();
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
    }

    /** Membuang "/" di akhir URL tanpa regex (menghindari Security Hotspot ReDoS). */
    static String stripTrailingSlashes(String value) {
        int end = value.length();
        while (end > 0 && value.charAt(end - 1) == '/') {
            end--;
        }
        return value.substring(0, end);
    }

    @Override
    public String generate(AiRequest request) {
        if (apiKey.isEmpty() || "MY_OPENAI_API_KEY".equals(apiKey)) {
            throw new DomainException(
                    "Asisten AI belum aktif: isi OPENAI_KEY pada file .env lalu jalankan ulang aplikasi.");
        }

        try {
            String requestJson = objectMapper.writeValueAsString(createRequestBody(request));
            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint + "/chat/completions"))
                    .timeout(Duration.ofSeconds(90))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(requestJson))
                    .build();

            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw OpenAiErrorMapper.fromHttp(response.statusCode(), response.body());
            }
            return extractText(objectMapper.readTree(response.body()));
        } catch (DomainException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new DomainException("Permintaan ke OpenAI dibatalkan.", e);
        } catch (HttpTimeoutException e) {
            throw new DomainException("OpenAI terlalu lama merespons (timeout). Silakan coba lagi.", e);
        } catch (IOException e) {
            throw new DomainException("Tidak dapat terhubung ke OpenAI. Periksa koneksi internet Anda.", e);
        } catch (RuntimeException e) {
            throw new DomainException("Respons OpenAI tidak dapat dibaca. Silakan coba lagi.", e);
        }
    }

    private Map<String, Object> createRequestBody(AiRequest request) {
        List<Map<String, Object>> content = new ArrayList<>();
        if (request.hasImage()) {
            String mimeType = request.imageMimeType() == null ? "image/jpeg" : request.imageMimeType();
            String dataUri = "data:" + mimeType + ";base64,"
                    + Base64.getEncoder().encodeToString(request.imageBytes());
            content.add(Map.of("type", "image_url", "image_url", Map.of("url", dataUri)));
        }
        content.add(Map.of("type", "text", "text", AiPromptBuilder.buildUserPrompt(request)));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("messages", List.of(
                Map.of("role", "system", CONTENT, AiPromptBuilder.systemInstruction()),
                Map.of("role", "user", CONTENT, content)
        ));
        body.put("temperature", 0.4);
        body.put("max_tokens", 8192);
        return body;
    }

    private String extractText(JsonNode root) {
        JsonNode content = root.path("choices").path(0).path("message").path(CONTENT);
        String result = content.asText("").trim();
        if (result.isEmpty()) {
            throw new DomainException("AI tidak mengembalikan jawaban. Silakan coba lagi.");
        }
        return result;
    }
}
