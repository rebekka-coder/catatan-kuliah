package org.delcom.ifs25011springbootcatatankuliah.usecase;

import org.delcom.ifs25011springbootcatatankuliah.domain.exception.DomainException;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.AiAssistMode;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.AiPreviewResult;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.AiAssistantPort;

public class AiAssistantUseCase {

    private final AiAssistantPort aiAssistantPort;

    public AiAssistantUseCase(AiAssistantPort aiAssistantPort) {
        this.aiAssistantPort = aiAssistantPort;
    }

    public AiPreviewResult generatePreview(
            AuthSession actor,
            String courseName,
            String rawInput,
            byte[] pdfBytes,
            AiAssistMode mode
    ) {
        if (actor == null || actor.userId() == null) {
            throw new DomainException("Silakan login terlebih dahulu.");
        }
        boolean hasText = rawInput != null && !rawInput.isBlank();
        boolean hasPdf = pdfBytes != null && pdfBytes.length > 0;
        if (!hasText && !hasPdf) {
            throw new DomainException("Masukkan teks/topik materi atau unggah file PDF terlebih dahulu.");
        }
        String safeCourse = (courseName == null || courseName.isBlank()) ? "Umum" : courseName.trim();
        AiAssistMode safeMode = mode != null ? mode : AiAssistMode.SUMMARY_KEY_POINTS;
        return aiAssistantPort.generatePreview(safeCourse, rawInput, pdfBytes, safeMode);
    }
}
