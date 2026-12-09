package org.delcom.ifs25011springbootcatatankuliah.domain.model;

/**
 * Hasil AI yang masih berupa pratinjau: belum disimpan ke database.
 */
public record AiPreviewResult(
        Long noteId,
        AiAssistMode mode,
        String suggestedTitle,
        String content
) {
}
