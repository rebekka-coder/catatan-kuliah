package org.delcom.ifs25011springbootcatatankuliah.adapter.ai;

import com.sun.net.httpserver.HttpServer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.delcom.ifs25011springbootcatatankuliah.domain.exception.DomainException;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.AiAssistMode;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.AiRequest;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.SourceType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class OpenAiAssistantAdapterTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private HttpServer server;

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void sendsOpenAiChatRequestWithMarkdownAndImageDataUri() throws Exception {
        AtomicReference<String> requestBody = new AtomicReference<>();
        AtomicReference<String> authorization = new AtomicReference<>();
        startServer(200, "{\"choices\":[{\"message\":{\"content\":\"## Hasil\\n\\nMarkdown\"}}]}",
                requestBody, authorization);

        AiRequest request = new AiRequest("PBO", "Sesi 1", "Dasar", "Catatan", null,
                SourceType.IMAGE, new byte[]{1, 2, 3}, "image/png", AiAssistMode.ANALOGY);
        String result = adapter("secret").generate(request);

        assertEquals("## Hasil\n\nMarkdown", result);
        assertEquals("Bearer secret", authorization.get());
        JsonNode sent = MAPPER.readTree(requestBody.get());
        assertEquals("gpt-test", sent.path("model").asText());
        assertEquals("system", sent.path("messages").path(0).path("role").asText());
        JsonNode parts = sent.path("messages").path(1).path("content");
        assertEquals("image_url", parts.path(0).path("type").asText());
        assertEquals("data:image/png;base64,AQID", parts.path(0).path("image_url").path("url").asText());
        assertTrue(parts.path(1).path("text").asText().contains("analogi"));
    }

    @Test
    void defaultsMissingEndpointModelAndImageMimeType() throws Exception {
        AtomicReference<String> requestBody = new AtomicReference<>();
        startServer(201, "{\"choices\":[{\"message\":{\"content\":\"ok\"}}]}", requestBody, null);
        OpenAiAssistantAdapter adapter = new OpenAiAssistantAdapter(
                endpoint() + "///", "secret", null, MAPPER);
        AiRequest request = new AiRequest("PBO", null, "Judul", null, null, SourceType.IMAGE,
                new byte[]{1}, null, null);
        assertEquals("ok", adapter.generate(request));
        JsonNode sent = MAPPER.readTree(requestBody.get());
        assertEquals("gpt-4o-mini", sent.path("model").asText());
        assertEquals("data:image/jpeg;base64,AQ==",
                sent.path("messages").path(1).path("content").path(0).path("image_url").path("url").asText());

        assertThrows(DomainException.class, () -> new OpenAiAssistantAdapter(
                null, null, " ", HttpClient.newHttpClient(), MAPPER).generate(simpleRequest()));
    }

    @Test
    void blankOrPlaceholderKeyFailsBeforeAnyHttpRequest() {
        for (String key : new String[]{"", "   ", null, "MY_OPENAI_API_KEY"}) {
            OpenAiAssistantAdapter adapter = new OpenAiAssistantAdapter(
                    "not a valid URI", key, "gpt-test", HttpClient.newHttpClient(), MAPPER);
            DomainException error = assertThrows(DomainException.class,
                    () -> adapter.generate(simpleRequest()));
            assertTrue(error.getMessage().contains("OPENAI_KEY"));
        }
    }

    @Test
    void mapsEveryRequiredHttpError() throws Exception {
        AtomicInteger status = new AtomicInteger(400);
        startServer(status::get, () -> "{\"error\":{\"message\":\"failure\"}}", null, null);
        OpenAiAssistantAdapter adapter = adapter("secret");
        for (int code : new int[]{400, 401, 403, 404, 429, 500, 503}) {
            status.set(code);
            DomainException error = assertThrows(DomainException.class,
                    () -> adapter.generate(simpleRequest()));
            assertFalse(error.getMessage().isBlank());
            if (code == 404) assertTrue(error.getMessage().contains("OPENAI_MODEL"));
            if (code == 401 || code == 403) assertTrue(error.getMessage().contains("OPENAI_KEY"));
        }
    }

    @Test
    void mapsResponsesBelowTheHttpSuccessRange() throws Exception {
        HttpClient client = mock(HttpClient.class);
        @SuppressWarnings("unchecked")
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(199);
        doReturn(response).when(client).send(any(), any());

        OpenAiAssistantAdapter adapter = new OpenAiAssistantAdapter(
                "http://localhost/v1", "secret", "model", client, MAPPER);
        assertTrue(assertThrows(DomainException.class, () -> adapter.generate(simpleRequest()))
                .getMessage().contains("HTTP 199"));
    }

    @Test
    void unreadableAndEmptyResponsesAreDomainErrors() throws Exception {
        AtomicReference<String> response = new AtomicReference<>("not-json");
        startServer(200, response::get, null, null);
        OpenAiAssistantAdapter adapter = adapter("secret");
        assertTrue(assertThrows(DomainException.class, () -> adapter.generate(simpleRequest()))
                .getMessage().contains("tidak dapat dibaca"));

        response.set("{\"choices\":[{\"message\":{\"content\":\"  \"}}]}");
        assertTrue(assertThrows(DomainException.class, () -> adapter.generate(simpleRequest()))
                .getMessage().contains("tidak mengembalikan"));
    }

    @Test
    void connectionFailureBecomesFriendlyDomainError() throws Exception {
        startServer(200, "{\"choices\":[{\"message\":{\"content\":\"ok\"}}]}", null, null);
        String endpoint = "http://127.0.0.1:" + server.getAddress().getPort() + "/v1";
        server.stop(0);
        OpenAiAssistantAdapter adapter = new OpenAiAssistantAdapter(
                endpoint, "secret", "gpt-test", HttpClient.newHttpClient(), MAPPER);
        assertTrue(assertThrows(DomainException.class, () -> adapter.generate(simpleRequest()))
                .getMessage().contains("Tidak dapat terhubung"));
    }

    @Test
    void mapsTimeoutAndInterruptedHttpClientFailures() throws Exception {
        HttpClient client = mock(HttpClient.class);
        OpenAiAssistantAdapter adapter = new OpenAiAssistantAdapter(
                "http://localhost/v1", "secret", "model", client, MAPPER);
        doThrow(new java.net.http.HttpTimeoutException("timeout"))
                .when(client).send(any(), any());
        assertTrue(assertThrows(DomainException.class, () -> adapter.generate(simpleRequest()))
                .getMessage().contains("timeout"));

        doThrow(new InterruptedException("interrupted"))
                .when(client).send(any(), any());
        try {
            assertTrue(assertThrows(DomainException.class, () -> adapter.generate(simpleRequest()))
                    .getMessage().contains("dibatalkan"));
            assertTrue(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted();
        }
    }

    private AiRequest simpleRequest() {
        return new AiRequest("PBO", null, "Dasar", "Catatan", null,
                SourceType.NONE, null, null, AiAssistMode.SUMMARY_TOPICS);
    }

    private OpenAiAssistantAdapter adapter(String key) {
        return new OpenAiAssistantAdapter(endpoint(), key, "gpt-test", MAPPER);
    }

    private String endpoint() {
        return "http://127.0.0.1:" + server.getAddress().getPort() + "/v1/";
    }

    private void startServer(int status, String body, AtomicReference<String> requestBody,
                             AtomicReference<String> authorization) throws IOException {
        startServer(() -> status, () -> body, requestBody, authorization);
    }

    private void startServer(int status, java.util.function.Supplier<String> body,
                             AtomicReference<String> requestBody,
                             AtomicReference<String> authorization) throws IOException {
        startServer(() -> status, body, requestBody, authorization);
    }

    private void startServer(java.util.function.IntSupplier status, java.util.function.Supplier<String> body,
                             AtomicReference<String> requestBody,
                             AtomicReference<String> authorization) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/chat/completions", exchange -> {
            if (requestBody != null) {
                requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            }
            if (authorization != null) {
                authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            }
            byte[] payload = body.get().getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status.getAsInt(), payload.length);
            exchange.getResponseBody().write(payload);
            exchange.close();
        });
        server.start();
    }
}
