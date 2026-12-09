package org.delcom.ifs25011springbootcatatankuliah.adapter.pdf;

import org.delcom.ifs25011springbootcatatankuliah.domain.exception.DomainException;
import org.delcom.ifs25011springbootcatatankuliah.support.TestPdfs;
import org.junit.jupiter.api.Test;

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
    }

    @Test
    void corruptFileGivesFriendlyError() {
        DomainException ex = assertThrows(DomainException.class,
                () -> extractor.extractText("ini bukan pdf sama sekali".getBytes()));
        assertTrue(ex.getMessage().contains("PDF"));
    }

    @Test
    void normalizeCollapsesWhitespaceAndTruncates() {
        assertEquals("a b\n\nc", PdfBoxTextExtractor.normalize("a \t b  \r\n\r\n\r\n\r\n c  \n"));
        String longText = "x".repeat(PdfBoxTextExtractor.MAX_CHARS + 10);
        assertTrue(PdfBoxTextExtractor.normalize(longText).contains("dipotong"));
    }
}
