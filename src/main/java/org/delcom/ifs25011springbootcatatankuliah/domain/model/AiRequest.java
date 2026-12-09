package org.delcom.ifs25011springbootcatatankuliah.domain.model;

/**
 * Seluruh bahan yang dikirim ke asisten AI untuk satu catatan.
 */
public record AiRequest(
        String courseName,
        String sessionLabel,
        String noteTitle,
        String noteContent,
        String extractedContent,
        SourceType sourceType,
        byte[] imageBytes,
        String imageMimeType,
        AiAssistMode mode
) {
    public boolean hasImage() {
        return imageBytes != null && imageBytes.length > 0;
    }

    public boolean hasNoteContent() {
        return noteContent != null && !noteContent.isBlank();
    }

    public boolean hasExtractedContent() {
        return extractedContent != null && !extractedContent.isBlank();
    }
}
