package org.delcom.ifs25011springbootcatatankuliah.domain.port;

public interface PdfTextExtractor {

    /**
     * Mengekstrak teks dari PDF. Mengembalikan string kosong jika PDF tidak memiliki lapisan teks (misalnya hasil scan).
     */
    String extractText(byte[] pdfBytes);
}
