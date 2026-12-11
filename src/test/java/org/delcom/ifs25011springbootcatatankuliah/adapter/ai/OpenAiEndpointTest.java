package org.delcom.ifs25011springbootcatatankuliah.adapter.ai;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OpenAiEndpointTest {

    @Test
    void stripTrailingSlashesRemovesOnlyTrailingSlashes() {
        assertEquals("https://x/v1", OpenAiAssistantAdapter.stripTrailingSlashes("https://x/v1///"));
        assertEquals("https://x/v1", OpenAiAssistantAdapter.stripTrailingSlashes("https://x/v1"));
        assertEquals("", OpenAiAssistantAdapter.stripTrailingSlashes("///"));
        assertEquals("", OpenAiAssistantAdapter.stripTrailingSlashes(""));
    }
}
