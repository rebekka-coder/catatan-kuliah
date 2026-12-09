package org.delcom.ifs25011springbootcatatankuliah.adapter.ai;

import org.delcom.ifs25011springbootcatatankuliah.domain.exception.DomainException;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.AiAssistMode;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.AiRequest;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.SourceType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GeminiPromptBuilderTest {

    private AiRequest request(AiAssistMode mode, String note, String extracted, SourceType type, byte[] image) {
        return new AiRequest("PBO", "Pertemuan 4", "Polimorfisme", note, extracted, type, image, "image/png", mode);
    }

    @Test
    void eachModeHasItsOwnInstruction() {
        String summary = GeminiPromptBuilder.modeInstruction(AiAssistMode.SUMMARY_TOPICS);
        String analogy = GeminiPromptBuilder.modeInstruction(AiAssistMode.ANALOGY);
        String gap = GeminiPromptBuilder.modeInstruction(AiAssistMode.GAP_CHECK);

        assertTrue(summary.contains("Topik yang Dibahas") && summary.contains("Poin Inti"));
        assertTrue(analogy.contains("analogi") && analogy.contains("Kesalahan Umum"));
        assertTrue(gap.contains("3 Pertanyaan Uji Pemahaman") && gap.contains("Belum Tercatat"));
        assertEquals(summary, GeminiPromptBuilder.modeInstruction(null));
    }

    @Test
    void promptIncludesContextNoteAndSourceLabels() {
        String pdf = GeminiPromptBuilder.buildUserPrompt(
                request(AiAssistMode.SUMMARY_TOPICS, "catatan saya", "isi pdf", SourceType.PDF, null));
        assertTrue(pdf.contains("Mata kuliah/topik: PBO"));
        assertTrue(pdf.contains("Sesi: Pertemuan 4"));
        assertTrue(pdf.contains("CATATAN MAHASISWA:\ncatatan saya"));
        assertTrue(pdf.contains("TEKS DOKUMEN PDF:\nisi pdf"));

        String yt = GeminiPromptBuilder.buildUserPrompt(
                request(AiAssistMode.ANALOGY, "", "kata dosen di video", SourceType.YOUTUBE, null));
        assertTrue(yt.contains("TRANSKRIP VIDEO:\nkata dosen di video"));
        assertFalse(yt.contains("CATATAN MAHASISWA"));
    }

    @Test
    void promptMentionsImageAndTruncatesVeryLongSources() {
        String withImage = GeminiPromptBuilder.buildUserPrompt(
                request(AiAssistMode.GAP_CHECK, "", "", SourceType.IMAGE, new byte[]{1}));
        assertTrue(withImage.contains("Gambar terlampir"));

        String longText = "a".repeat(GeminiPromptBuilder.MAX_SOURCE_CHARS + 500);
        String truncated = GeminiPromptBuilder.buildUserPrompt(
                request(AiAssistMode.SUMMARY_TOPICS, "", longText, SourceType.PDF, null));
        assertTrue(truncated.contains("materi dipotong"));
        assertTrue(truncated.length() < GeminiPromptBuilder.MAX_SOURCE_CHARS + 1000);
    }

    @Test
    void httpErrorsBecomeFriendlyMessages() {
        assertTrue(GeminiErrorMapper.fromHttp(400, "{\"error\":{\"message\":\"API key not valid.\"}}")
                .getMessage().contains("API key Gemini tidak valid"));
        assertTrue(GeminiErrorMapper.fromHttp(403, "").getMessage().contains("GEMINI_API_KEY"));
        assertTrue(GeminiErrorMapper.fromHttp(404, "").getMessage().contains("GEMINI_MODEL"));
        assertTrue(GeminiErrorMapper.fromHttp(429, "").getMessage().contains("Kuota"));
        assertTrue(GeminiErrorMapper.fromHttp(503, "").getMessage().contains("bermasalah"));
        assertTrue(GeminiErrorMapper.fromHttp(418, null).getMessage().contains("418"));
        assertInstanceOf(DomainException.class, GeminiErrorMapper.fromHttp(500, null));
    }
}
