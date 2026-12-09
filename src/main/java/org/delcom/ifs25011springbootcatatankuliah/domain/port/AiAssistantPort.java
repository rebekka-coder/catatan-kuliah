package org.delcom.ifs25011springbootcatatankuliah.domain.port;

import org.delcom.ifs25011springbootcatatankuliah.domain.model.AiRequest;

public interface AiAssistantPort {

    /**
     * Menghasilkan teks (Markdown) untuk satu permintaan belajar. Melempar DomainException berpesan ramah jika gagal.
     */
    String generate(AiRequest request);
}
