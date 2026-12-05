package org.delcom.ifs25011springbootcatatankuliah.domain.port;

import org.delcom.ifs25011springbootcatatankuliah.domain.model.AiAssistMode;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.AiPreviewResult;

public interface AiAssistantPort {

    AiPreviewResult generatePreview(String courseName, String rawInput, byte[] pdfBytes, AiAssistMode mode);
}
