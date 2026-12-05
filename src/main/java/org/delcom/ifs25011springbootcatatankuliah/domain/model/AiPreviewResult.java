package org.delcom.ifs25011springbootcatatankuliah.domain.model;

public record AiPreviewResult(
        String suggestedTitle,
        String structuredContent,
        String summary,
        String flashcards
) {
}
