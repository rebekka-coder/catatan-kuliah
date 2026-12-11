package org.delcom.ifs25011springbootcatatankuliah.domain.model;

import java.util.Arrays;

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

    // Record dengan field array wajib meng-override equals/hashCode/toString agar isi array
    // dibandingkan berdasarkan nilainya, bukan referensinya (aturan Sonar java:S6218).

    @Override
    public boolean equals(Object other) {
        return other instanceof AiRequest that && Arrays.deepEquals(components(), that.components());
    }

    @Override
    public int hashCode() {
        return Arrays.deepHashCode(components());
    }

    @Override
    public String toString() {
        int imageSize = imageBytes == null ? 0 : imageBytes.length;
        return "AiRequest[courseName=" + courseName
                + ", sessionLabel=" + sessionLabel
                + ", noteTitle=" + noteTitle
                + ", sourceType=" + sourceType
                + ", imageBytes=" + imageSize
                + ", imageMimeType=" + imageMimeType
                + ", mode=" + mode + "]";
    }

    private Object[] components() {
        return new Object[]{courseName, sessionLabel, noteTitle, noteContent, extractedContent,
                sourceType, imageBytes, imageMimeType, mode};
    }
}
