package org.delcom.ifs25011springbootcatatankuliah.adapter.ai;

import org.delcom.ifs25011springbootcatatankuliah.domain.exception.DomainException;

/**
 * Mengubah kegagalan HTTP dari Gemini menjadi pesan yang ramah dibaca mahasiswa.
 */
final class GeminiErrorMapper {

    private GeminiErrorMapper() {
    }

    static DomainException fromHttp(int status, String body) {
        String lowerBody = body == null ? "" : body.toLowerCase();
        if (status == 400 && (lowerBody.contains("api key not valid") || lowerBody.contains("api_key_invalid"))) {
            return new DomainException("API key Gemini tidak valid. Periksa GEMINI_API_KEY pada file .env.");
        }
        return switch (status) {
            case 400 -> new DomainException("Permintaan ke AI ditolak. Materi mungkin terlalu besar atau formatnya tidak didukung.");
            case 401, 403 -> new DomainException("API key Gemini ditolak atau belum punya akses. Periksa GEMINI_API_KEY pada file .env.");
            case 404 -> new DomainException("Model Gemini tidak ditemukan. Periksa GEMINI_MODEL pada file .env.");
            case 429 -> new DomainException("Kuota atau batas permintaan Gemini sedang penuh. Tunggu beberapa saat lalu coba lagi.");
            default -> status >= 500
                    ? new DomainException("Layanan Gemini sedang bermasalah. Coba lagi beberapa saat lagi.")
                    : new DomainException("Gagal memanggil Gemini AI (HTTP " + status + ").");
        };
    }
}
