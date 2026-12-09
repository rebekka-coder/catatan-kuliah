package org.delcom.ifs25011springbootcatatankuliah.adapter.pdf;

import org.delcom.ifs25011springbootcatatankuliah.domain.exception.DomainException;
import org.delcom.ifs25011springbootcatatankuliah.support.TestPdfs;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.encryption.AccessPermission;
import org.apache.pdfbox.pdmodel.encryption.StandardProtectionPolicy;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;

import static org.junit.jupiter.api.Assertions.*;

class PdfBoxTextExtractorTest {

    private final PdfBoxTextExtractor extractor = new PdfBoxTextExtractor();

    @Test
    void extractsTextFromPdf() {
        String text = extractor.extractText(TestPdfs.simplePdf("Polimorfisme dan Enkapsulasi"));
        assertEquals("Polimorfisme dan Enkapsulasi", text);
    }

    @Test
    void pdfWithoutTextLayerGivesEmptyString() {
        assertEquals("", extractor.extractText(TestPdfs.simplePdf("")));
        assertEquals("", extractor.extractText(null));
        assertEquals("", extractor.extractText(new byte[0]));
    }

    @Test
    void corruptFileGivesFriendlyError() {
        DomainException ex = assertThrows(DomainException.class,
                () -> extractor.extractText("ini bukan pdf sama sekali".getBytes()));
        assertTrue(ex.getMessage().contains("PDF"));
    }

    @Test
    void passwordProtectedPdfGivesSpecificFriendlyError() throws Exception {
        byte[] protectedPdf;
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            document.addPage(new PDPage());
            StandardProtectionPolicy policy = new StandardProtectionPolicy(
                    "owner-password", "user-password", new AccessPermission());
            policy.setEncryptionKeyLength(128);
            document.protect(policy);
            document.save(output);
            protectedPdf = output.toByteArray();
        }
        DomainException error = assertThrows(DomainException.class, () -> extractor.extractText(protectedPdf));
        assertTrue(error.getMessage().contains("password"));
    }

    @Test
    void normalizeCollapsesWhitespaceAndTruncates() {
        assertEquals("", PdfBoxTextExtractor.normalize(null));
        assertEquals("a b\n\nc", PdfBoxTextExtractor.normalize("a \t b  \r\n\r\n\r\n\r\n c  \n"));
        String longText = "x".repeat(PdfBoxTextExtractor.MAX_CHARS + 10);
        assertTrue(PdfBoxTextExtractor.normalize(longText).contains("dipotong"));
    }
}
