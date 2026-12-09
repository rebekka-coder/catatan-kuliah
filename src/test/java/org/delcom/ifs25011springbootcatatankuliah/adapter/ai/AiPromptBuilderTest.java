package org.delcom.ifs25011springbootcatatankuliah.adapter.ai;

import org.delcom.ifs25011springbootcatatankuliah.domain.model.AiAssistMode;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.AiRequest;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.SourceType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AiPromptBuilderTest {

    private AiRequest request(AiAssistMode mode, String note, String extracted, SourceType type, byte[] image) {
        return new AiRequest("PBO", "Pertemuan 4", "Polimorfisme", note, extracted, type,
                image, "image/png", mode);
    }

    @Test
    void buildsModeInstructionsAndDefaultsNullMode() {
        String summary = AiPromptBuilder.modeInstruction(AiAssistMode.SUMMARY_TOPICS);
        assertTrue(summary.contains("Topik yang Dibahas") && summary.contains("Poin Inti"));
        assertTrue(AiPromptBuilder.modeInstruction(AiAssistMode.ANALOGY).contains("analogi"));
        assertTrue(AiPromptBuilder.modeInstruction(AiAssistMode.GAP_CHECK).contains("3 Pertanyaan"));
        assertEquals(summary, AiPromptBuilder.modeInstruction(null));
        assertTrue(AiPromptBuilder.systemInstruction().contains("Markdown"));
    }

    @Test
    void buildsPromptForDifferentSourcesAndOptionalContext() {
        String pdf = AiPromptBuilder.buildUserPrompt(
                request(AiAssistMode.SUMMARY_TOPICS, "catatan saya", "isi pdf", SourceType.PDF, null));
        assertTrue(pdf.contains("Mata kuliah/topik: PBO"));
        assertTrue(pdf.contains("Sesi: Pertemuan 4"));
        assertTrue(pdf.contains("CATATAN MAHASISWA:\ncatatan saya"));
        assertTrue(pdf.contains("TEKS DOKUMEN PDF:\nisi pdf"));

        String video = AiPromptBuilder.buildUserPrompt(
                request(AiAssistMode.ANALOGY, " ", "transkrip", SourceType.YOUTUBE, null));
        assertFalse(video.contains("CATATAN MAHASISWA"));
        assertTrue(video.contains("TRANSKRIP VIDEO:\ntranskrip"));
        assertFalse(AiPromptBuilder.buildUserPrompt(
                new AiRequest("PBO", " ", "Judul", null, null, SourceType.NONE,
                        null, null, AiAssistMode.SUMMARY_TOPICS)).contains("Sesi:"));

        String image = AiPromptBuilder.buildUserPrompt(
                request(AiAssistMode.GAP_CHECK, null, null, SourceType.IMAGE, new byte[]{1}));
        assertTrue(image.contains("Gambar terlampir"));
        assertFalse(image.contains("TEKS DOKUMEN PDF"));
    }

    @Test
    void truncatesLongSourceTextAtConfiguredLimit() {
        String text = "a".repeat(AiPromptBuilder.MAX_SOURCE_CHARS + 500);
        String prompt = AiPromptBuilder.buildUserPrompt(
                request(AiAssistMode.SUMMARY_TOPICS, text, "", SourceType.NONE, null));
        assertTrue(prompt.contains("materi dipotong"));
        assertTrue(prompt.length() < AiPromptBuilder.MAX_SOURCE_CHARS + 1000);
    }
}
