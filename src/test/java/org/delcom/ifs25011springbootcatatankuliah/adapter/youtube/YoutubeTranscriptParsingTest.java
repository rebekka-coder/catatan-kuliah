package org.delcom.ifs25011springbootcatatankuliah.adapter.youtube;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Menguji parser manual (pengganti regex) agar seluruh cabangnya tercakup. */
class YoutubeTranscriptParsingTest {

    @Test
    void jsonStringValueHandlesMissingColonNonStringAndUnterminatedValues() {
        assertNull(YoutubeTranscriptAdapter.jsonStringValue("{}", "baseUrl"));
        assertNull(YoutubeTranscriptAdapter.jsonStringValue("{\"baseUrl\" x}", "baseUrl"));
        assertNull(YoutubeTranscriptAdapter.jsonStringValue("{\"baseUrl\":", "baseUrl"));
        assertNull(YoutubeTranscriptAdapter.jsonStringValue("{\"baseUrl\":\"abc", "baseUrl"));
        assertEquals("ok", YoutubeTranscriptAdapter.jsonStringValue(
                "{\"baseUrl\": 5, \"baseUrl\" : \"ok\"}", "baseUrl"));
        assertEquals("a\\\"b", YoutubeTranscriptAdapter.jsonStringValue("{\"k\":\"a\\\"b\"}", "k"));
    }

    @Test
    void extractCuesOnlyReadsCompleteTextAndParagraphElements() {
        assertEquals(List.of(), YoutubeTranscriptAdapter.extractCues("<p"));
        assertEquals(List.of(), YoutubeTranscriptAdapter.extractCues(
                "<px>a</px><p_>b</p_><p\u00e9>c</p\u00e9><text>d"));
        assertEquals(List.of("a", "b"), YoutubeTranscriptAdapter.extractCues("<p>a</p><text x=\"1\">b</text>"));
    }
}
