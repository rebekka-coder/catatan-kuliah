package org.delcom.ifs25011springbootcatatankuliah.domain.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AiRequestEqualityTest {

    private static AiRequest request(byte[] image, AiAssistMode mode) {
        return new AiRequest("PBO", "Sesi 1", "Judul", "isi", "ekstrak",
                SourceType.IMAGE, image, "image/png", mode);
    }

    @Test
    void equalsAndHashCodeComparePositionalArrayContent() {
        AiRequest first = request(new byte[]{1, 2}, AiAssistMode.SUMMARY_TOPICS);
        AiRequest second = request(new byte[]{1, 2}, AiAssistMode.SUMMARY_TOPICS);

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }

    @Test
    void differentArrayContentOrOtherFieldMakesRequestsDifferent() {
        AiRequest base = request(new byte[]{1, 2}, AiAssistMode.SUMMARY_TOPICS);

        assertNotEquals(base, request(new byte[]{1, 3}, AiAssistMode.SUMMARY_TOPICS));
        assertNotEquals(base, request(new byte[]{1, 2}, AiAssistMode.ANALOGY));
        assertEquals(request(null, null), request(null, null));
    }

    @Test
    void neverEqualsNullOrOtherType() {
        AiRequest base = request(new byte[]{1}, AiAssistMode.GAP_CHECK);
        Object nothing = null;
        Object otherType = "bukan AiRequest";

        assertNotEquals(base, nothing);
        assertNotEquals(base, otherType);
    }

    @Test
    void toStringShowsImageSizeInsteadOfRawBytes() {
        String withImage = request(new byte[]{1, 2, 3}, AiAssistMode.SUMMARY_TOPICS).toString();
        String withoutImage = request(null, AiAssistMode.SUMMARY_TOPICS).toString();

        assertTrue(withImage.startsWith("AiRequest["));
        assertTrue(withImage.contains("imageBytes=3"));
        assertTrue(withoutImage.contains("imageBytes=0"));
    }
}
