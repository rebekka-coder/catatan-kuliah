package org.delcom.ifs25011springbootcatatankuliah.adapter.ai;

import org.delcom.ifs25011springbootcatatankuliah.domain.exception.DomainException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OpenAiErrorMapperTest {

    @Test
    void mapsInvalidKeyAndEachHttpStatusToHelpfulMessages() {
        assertTrue(OpenAiErrorMapper.fromHttp(400, "{\"error\":\"invalid_api_key\"}")
                .getMessage().contains("OPENAI_KEY"));
        assertTrue(OpenAiErrorMapper.fromHttp(400, "{\"error\":\"API key expired\"}")
                .getMessage().contains("OPENAI_KEY"));
        assertTrue(OpenAiErrorMapper.fromHttp(400, "").getMessage().contains("formatnya"));
        assertTrue(OpenAiErrorMapper.fromHttp(401, null).getMessage().contains("OPENAI_KEY"));
        assertTrue(OpenAiErrorMapper.fromHttp(403, "").getMessage().contains("OPENAI_KEY"));
        assertTrue(OpenAiErrorMapper.fromHttp(404, "").getMessage().contains("OPENAI_MODEL"));
        assertTrue(OpenAiErrorMapper.fromHttp(429, "").getMessage().contains("Kuota"));
        assertTrue(OpenAiErrorMapper.fromHttp(500, "").getMessage().contains("bermasalah"));
        assertTrue(OpenAiErrorMapper.fromHttp(418, "").getMessage().contains("418"));
        assertInstanceOf(DomainException.class, OpenAiErrorMapper.fromHttp(503, ""));
    }
}
