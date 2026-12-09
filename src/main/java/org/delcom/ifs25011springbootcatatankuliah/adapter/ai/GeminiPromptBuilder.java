package org.delcom.ifs25011springbootcatatankuliah.adapter.ai;

import org.delcom.ifs25011springbootcatatankuliah.domain.model.AiAssistMode;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.AiRequest;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.SourceType;

/**
 * Menyusun prompt untuk Gemini. Dipisah dari adapter HTTP agar mudah diuji tanpa jaringan.
 */
final class GeminiPromptBuilder {

    static final int MAX_SOURCE_CHARS = 60_000;

    private GeminiPromptBuilder() {
    }

    static String systemInstruction() {
        return "Kamu adalah asisten belajar untuk mahasiswa Indonesia. Jawab dalam bahasa Indonesia yang rapi, ringkas, "
                + "dan akurat dengan format Markdown. Hanya gunakan informasi dari materi yang diberikan; jika materi tidak "
                + "cukup untuk menjawab suatu bagian, katakan terus terang dan jangan mengarang fakta.";
    }

    static String buildUserPrompt(AiRequest request) {
        StringBuilder sb = new StringBuilder();
        sb.append("Mata kuliah/topik: ").append(request.courseName()).append('\n');
        if (request.sessionLabel() != null && !request.sessionLabel().isBlank()) {
            sb.append("Sesi: ").append(request.sessionLabel()).append('\n');
        }
        sb.append("Judul catatan: ").append(request.noteTitle()).append("\n\n");
        sb.append("TUGAS:\n").append(modeInstruction(request.mode())).append("\n\n");

        if (request.hasImage()) {
            sb.append("Gambar terlampir adalah materi (diagram, slide, atau foto papan tulis). ")
                    .append("Baca isinya dengan teliti sebelum menjawab.\n\n");
        }
        if (request.hasNoteContent()) {
            sb.append("CATATAN MAHASISWA:\n").append(truncate(request.noteContent())).append("\n\n");
        }
        if (request.hasExtractedContent()) {
            String label = request.sourceType() == SourceType.YOUTUBE ? "TRANSKRIP VIDEO" : "TEKS DOKUMEN PDF";
            sb.append(label).append(":\n").append(truncate(request.extractedContent())).append("\n");
        }
        return sb.toString().trim();
    }

    static String modeInstruction(AiAssistMode mode) {
        AiAssistMode effective = mode != null ? mode : AiAssistMode.SUMMARY_TOPICS;
        return switch (effective) {
            case SUMMARY_TOPICS ->
                    "Jelaskan materi ini membahas apa saja, lalu rangkum poin-poin intinya. Gunakan bagian: "
                            + "## Topik yang Dibahas (daftar topik berurutan), ## Poin Inti (konsep, definisi, aturan penting), "
                            + "dan ## Istilah Penting (istilah beserta arti singkatnya).";
            case ANALOGY ->
                    "Terjemahkan konsep-konsep yang paling rumit dari materi ini menjadi analogi sehari-hari yang mudah "
                            + "dibayangkan mahasiswa. Gunakan bagian: ## Konsep & Analogi (konsep, analogi, dan di mana analogi itu "
                            + "berhenti berlaku) dan ## Kesalahan Umum saat Ujian/Praktikum (beserta cara menghindarinya).";
            case GAP_CHECK ->
                    "Periksa materi ini secara kritis. Gunakan bagian: ## Bagian Penting yang Belum Tercatat "
                            + "(konsep, definisi, atau langkah yang lazim muncul pada topik ini tetapi belum ada di catatan), "
                            + "## 3 Pertanyaan Uji Pemahaman (tepat tiga pertanyaan berjenjang), dan ## Kunci Jawaban Singkat.";
        };
    }

    private static String truncate(String text) {
        String trimmed = text.trim();
        if (trimmed.length() <= MAX_SOURCE_CHARS) {
            return trimmed;
        }
        return trimmed.substring(0, MAX_SOURCE_CHARS) + "\n[... materi dipotong karena terlalu panjang ...]";
    }
}
