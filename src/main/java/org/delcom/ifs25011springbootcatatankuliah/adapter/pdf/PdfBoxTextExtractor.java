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
        String text = raw.replace("\r\n", "\n").replace('\r', '\n')
                .replaceAll("[ \\t\\x0B\\f]+", " ")
                .replaceAll(" *\n *", "\n")
                .replaceAll("\n{3,}", "\n\n")
                .trim();
        if (text.length() > MAX_CHARS) {
            text = text.substring(0, MAX_CHARS) + "\n\n[Teks dipotong karena terlalu panjang.]";
        }
        return text;
    }
}
