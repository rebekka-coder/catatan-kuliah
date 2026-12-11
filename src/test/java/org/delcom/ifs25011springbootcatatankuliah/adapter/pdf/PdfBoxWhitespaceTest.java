package org.delcom.ifs25011springbootcatatankuliah.adapter.pdf;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PdfBoxWhitespaceTest {

    @Test
    void collapseWhitespaceHandlesEveryHorizontalSpaceAndNewlineRun() {
        assertEquals("a b c d e\nf\n\ng\n",
                PdfBoxTextExtractor.collapseWhitespace("a\u000Bb\fc\td  e\n f\n\n\ng\n"));
        assertEquals("x\n\n", PdfBoxTextExtractor.collapseWhitespace("x\n\n"));
        assertEquals("y", PdfBoxTextExtractor.collapseWhitespace("y"));
    }
}
