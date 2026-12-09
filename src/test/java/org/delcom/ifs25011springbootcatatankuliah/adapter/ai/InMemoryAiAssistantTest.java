package org.delcom.ifs25011springbootcatatankuliah.adapter.ai;

import org.delcom.ifs25011springbootcatatankuliah.domain.model.AiRequest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InMemoryAiAssistantTest {

    @Test
    void returnsDefaultAndConfiguredMarkdownWithoutNetwork() {
        assertEquals("## Ringkasan\n\nContoh hasil asisten AI untuk pengujian.",
                new InMemoryAiAssistant().generate(null));
        assertEquals("## Tetap", new InMemoryAiAssistant("## Tetap").generate((AiRequest) null));
    }
}
