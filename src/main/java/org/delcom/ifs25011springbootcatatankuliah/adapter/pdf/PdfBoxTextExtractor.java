package org.delcom.ifs25011springbootcatatankuliah.adapter.pdf;

import org.delcom.ifs25011springbootcatatankuliah.domain.exception.DomainException;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.PdfTextExtractor;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.IOException;

public class PdfBoxTextExtractor implements PdfTextExtractor {

    static final int MAX_CHARS = 150_000;
    private static final int MAX_PAGES = 300;

    @Override
    public String extractText(byte[] pdfBytes) {
        if (pdfBytes == null || pdfBytes.length == 0) {
            return "";
        }
        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            stripper.setStartPage(1);
            stripper.setEndPage(Math.min(document.getNumberOfPages(), MAX_PAGES));
            return normalize(stripper.getText(document));
        } catch (InvalidPasswordException e) {
            throw new DomainException("PDF dilindungi password sehingga teksnya tidak dapat dibaca.", e);
        } catch (IOException e) {
            throw new DomainException("File PDF tidak dapat dibaca. Pastikan file tidak rusak.", e);
        }
    }

    static String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        String text = collapseWhitespace(raw.replace("\r\n", "\n").replace('\r', '\n')).trim();
        if (text.length() > MAX_CHARS) {
            text = text.substring(0, MAX_CHARS) + "\n\n[Teks dipotong karena terlalu panjang.]";
        }
        return text;
    }

    /**
     * Merapikan spasi tanpa regex (aman dari ReDoS): spasi/tab beruntun jadi satu spasi, spasi di sekitar
     * baris baru dibuang, dan lebih dari satu baris kosong beruntun diringkas menjadi satu baris kosong.
     */
    static String collapseWhitespace(String text) {
        StringBuilder out = new StringBuilder(text.length());
        int newlines = 0;
        boolean pendingSpace = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\n') {
                newlines++;
                pendingSpace = false;
            } else if (c == ' ' || c == '\t' || c == '\u000B' || c == '\f') {
                pendingSpace = newlines == 0;
            } else {
                out.append(separator(newlines, pendingSpace));
                out.append(c);
                newlines = 0;
                pendingSpace = false;
            }
        }
        out.append(separator(newlines, false));
        return out.toString();
    }

    private static String separator(int newlines, boolean pendingSpace) {
        if (newlines > 1) {
            return "\n\n";
        }
        if (newlines == 1) {
            return "\n";
        }
        return pendingSpace ? " " : "";
    }
}
