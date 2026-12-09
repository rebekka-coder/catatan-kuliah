package org.delcom.ifs25011springbootcatatankuliah.adapter.ai;

import org.delcom.ifs25011springbootcatatankuliah.domain.exception.DomainException;

final class OpenAiErrorMapper {

    private OpenAiErrorMapper() {
    }

    static DomainException fromHttp(int status, String body) {
        String lowerBody = body == null ? "" : body.toLowerCase();
        if (status == 400 && (lowerBody.contains("api key") || lowerBody.contains("invalid_api_key"))) {
            return new DomainException("API key OpenAI tidak valid. Periksa OPENAI_KEY pada file .env.");
        }
        return switch (status) {
            case 400 -> new DomainException("Permintaan ke AI ditolak. Materi mungkin terlalu besar atau formatnya tidak didukung.");
            case 401, 403 -> new DomainException("API key OpenAI ditolak atau belum punya akses. Periksa OPENAI_KEY pada file .env.");
            case 404 -> new DomainException("Model OpenAI tidak ditemukan. Periksa OPENAI_MODEL pada file .env.");
            case 429 -> new DomainException("Kuota atau batas permintaan OpenAI sedang penuh. Tunggu beberapa saat lalu coba lagi.");
            default -> status >= 500
                    ? new DomainException("Layanan OpenAI sedang bermasalah. Coba lagi beberapa saat lagi.")
                    : new DomainException("Gagal memanggil OpenAI (HTTP " + status + ").");
        };
    }
}
