package org.delcom.ifs25011springbootcatatankuliah.adapter.ai;

import org.delcom.ifs25011springbootcatatankuliah.domain.model.AiRequest;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.AiAssistantPort;

public class InMemoryAiAssistant implements AiAssistantPort {

    private final String response;

    public InMemoryAiAssistant() {
        this("## Ringkasan\n\nContoh hasil asisten AI untuk pengujian.");
    }

    public InMemoryAiAssistant(String response) {
        this.response = response;
    }

    @Override
    public String generate(AiRequest request) {
        return response;
    }
}
