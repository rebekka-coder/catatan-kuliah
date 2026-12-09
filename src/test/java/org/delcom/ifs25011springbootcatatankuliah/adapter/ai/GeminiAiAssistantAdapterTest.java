package org.delcom.ifs25011springbootcatatankuliah.adapter.ai;

import org.delcom.ifs25011springbootcatatankuliah.domain.exception.DomainException;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.AiAssistMode;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.AiRequest;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.SourceType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeminiAiAssistantAdapterTest {

    private final AiRequest request = new AiRequest(
            "PBO", null, "Judul", "isi", null, SourceType.NONE, null, null, AiAssistMode.SUMMARY_TOPICS);

    @Test
    void blankOrPlaceholderApiKeyGivesFriendlyMessageWithoutNetworkCall() {
        for (String key : new String[]{"", "   ", null, "MY_GEMINI_API_KEY"}) {
            GeminiAiAssistantAdapter adapter = new GeminiAiAssistantAdapter(key, "gemini-2.5-flash", null);
            DomainException ex = assertThrows(DomainException.class, () -> adapter.generate(request));
            assertTrue(ex.getMessage().contains("GEMINI_API_KEY"));
        }
    }
}
