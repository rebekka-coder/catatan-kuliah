package org.delcom.ifs25011springbootcatatankuliah.adapter.ai;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.delcom.ifs25011springbootcatatankuliah.domain.exception.DomainException;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.AiAssistMode;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.AiPreviewResult;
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
    public AiPreviewResult generatePreview(String courseName, String rawInput, byte[] pdfBytes, AiAssistMode mode) {
        if (apiKey.isEmpty() || "MY_GEMINI_API_KEY".equals(apiKey)) {
            throw new DomainException("GEMINI_API_KEY belum dikonfigurasi pada file .env.");
        }

        String modePrompt = buildModePrompt(mode);

        StringBuilder instructions = new StringBuilder();
        instructions.append("Mata Kuliah: ").append(courseName).append("\n\n");
        instructions.append("Tugas: ").append(modePrompt);
        if (pdfBytes != null && pdfBytes.length > 0) {
            instructions.append("\n\nAnalisis dokumen PDF materi kuliah terlampir secara menyeluruh dan ekstrak inti materinya.");
        }
        if (rawInput != null && !rawInput.isBlank()) {
            instructions.append("\n\nCatatan / Instruksi Tambahan:\n").append(rawInput.trim());
        }

        List<Map<String, Object>> parts = new ArrayList<>();
        if (pdfBytes != null && pdfBytes.length > 0) {
            parts.add(Map.of(
                    "inlineData", Map.of(
                            "mimeType", "application/pdf",
                            "data", Base64.getEncoder().encodeToString(pdfBytes)
                    )
            ));
        }
        parts.add(Map.of("text", instructions.toString()));

        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "OBJECT");
        schema.put("properties", Map.of(
                "suggestedTitle", Map.of("type", "STRING"),
                "structuredContent", Map.of("type", "STRING"),
                "summary", Map.of("type", "STRING"),
                "flashcards", Map.of("type", "STRING")
        ));
        schema.put("required", List.of("suggestedTitle", "structuredContent", "summary", "flashcards"));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("systemInstruction", Map.of(
                "parts", List.of(Map.of(
                        "text",
                        "Kamu adalah asisten akademik mahasiswa Indonesia untuk menyusun dan meringkas catatan kuliah. Jawab dalam bahasa Indonesia yang rapi, akurat, dan mudah dipelajari."
                ))
        ));
        body.put("contents", List.of(Map.of("parts", parts)));
        body.put("generationConfig", Map.of(
                "responseMimeType", "application/json",
                "responseSchema", schema
        ));

        try {
            String requestJson = objectMapper.writeValueAsString(body);
            String endpoint = "https://generativelanguage.googleapis.com/v1beta/models/"
                    + model + ":generateContent?key=" + apiKey;

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint))
                    .timeout(Duration.ofSeconds(45))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestJson))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new DomainException("Gagal memanggil Gemini API (HTTP " + response.statusCode() + ").");
            }

            JsonNode root = objectMapper.readTree(response.body());
            JsonNode textNode = root.path("candidates").path(0).path("content").path("parts").path(0).path("text");
            String rawText = textNode.asText("").trim();
            if (rawText.isEmpty()) {
                throw new DomainException("AI tidak mengembalikan respons. Silakan coba lagi.");
            }

            JsonNode parsed = objectMapper.readTree(rawText);
            String suggestedTitle = parsed.path("suggestedTitle").asText("Catatan " + courseName).trim();
            String structuredContent = parsed.path("structuredContent").asText(
                    rawInput != null && !rawInput.isBlank() ? rawInput.trim() : "Ringkasan materi PDF."
            ).trim();
            String summary = parsed.path("summary").asText("").trim();
            String flashcards = parsed.path("flashcards").asText("").trim();

            return new AiPreviewResult(suggestedTitle, structuredContent, summary, flashcards);
        } catch (DomainException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new DomainException("Permintaan ke Gemini AI dibatalkan.", e);
        } catch (HttpTimeoutException e) {
            throw new DomainException("Permintaan ke Gemini AI melebihi batas waktu (timeout). Silakan coba lagi.", e);
        } catch (IOException e) {
            throw new DomainException("Terjadi kesalahan jaringan saat menghubungi Gemini AI: " + e.getMessage(), e);
        }
    }

    private String buildModePrompt(AiAssistMode mode) {
        AiAssistMode effective = mode != null ? mode : AiAssistMode.SUMMARY_KEY_POINTS;
        return switch (effective) {
            case SUMMARY_KEY_POINTS ->
                    "Ringkas topik atau teks materi menjadi poin-poin inti yang padat dan terstruktur "
                            + "(konsep utama, definisi istilah penting), serta sertakan 3 sampai 5 soal latihan/flashcard singkat.";
            case EVERYDAY_ANALOGY ->
                    "Ubah konsep materi kuliah yang rumit atau kaku menjadi penjelasan sederhana menggunakan analogi "
                            + "kehidupan kampus/sehari-hari yang mudah dibayangkan mahasiswa. Di bagian akhir atau flashcards, "
                            + "sertakan contoh kesalahan umum yang sering dilakukan mahasiswa saat ujian atau praktikum beserta cara menghindarinya.";
            case GAP_DETECTOR ->
                    "Analisis topik atau isi catatan kuliah yang diberikan secara kritis (Gap Detector), lalu identifikasi "
                            + "konsep penting, definisi, aturan, contoh kasus, atau detail yang belum tercatat namun biasanya muncul "
                            + "dalam materi kuliah atau ujian. Susun hasilnya dalam format bagian yang sudah ada vs bagian yang perlu dilengkapi.";
        };
    }
}
