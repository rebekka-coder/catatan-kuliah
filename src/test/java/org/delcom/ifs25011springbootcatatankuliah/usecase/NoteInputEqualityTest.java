package org.delcom.ifs25011springbootcatatankuliah.usecase;

import org.delcom.ifs25011springbootcatatankuliah.domain.model.SourceType;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.StudyStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NoteInputEqualityTest {

    private static NoteInput input(byte[] file) {
        return NoteInput.text("Judul", "PBO", "Sesi 1", StudyStatus.BARU_DICATAT, "isi")
                .withFile(SourceType.PDF, file, "slide.pdf", "application/pdf");
    }

    @Test
    void equalsAndHashCodeComparePositionalArrayContent() {
        NoteInput first = input(new byte[]{1, 2});
        NoteInput second = input(new byte[]{1, 2});

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }

    @Test
    void differentArrayContentOrOtherFieldMakesInputsDifferent() {
        NoteInput base = input(new byte[]{1, 2});

        assertNotEquals(base, input(new byte[]{9}));
        assertNotEquals(base, base.keepingSource(SourceType.PDF, "teks"));
        assertEquals(input(null), input(null));
    }

    @Test
    void neverEqualsNullOrOtherType() {
        NoteInput base = input(new byte[]{1});
        Object nothing = null;
        Object otherType = "bukan NoteInput";

        assertNotEquals(base, nothing);
        assertNotEquals(base, otherType);
    }

    @Test
    void toStringShowsFileSizeInsteadOfRawBytes() {
        String withFile = input(new byte[]{1, 2, 3, 4}).toString();
        String withoutFile = input(null).toString();

        assertTrue(withFile.startsWith("NoteInput["));
        assertTrue(withFile.contains("fileBytes=4"));
        assertTrue(withoutFile.contains("fileBytes=0"));
    }
}
