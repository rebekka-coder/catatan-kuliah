package org.delcom.ifs25011springbootcatatankuliah.usecase;

import org.delcom.ifs25011springbootcatatankuliah.domain.model.SourceType;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.StudyStatus;

import java.util.Arrays;

/**
 * Data masukan pembuatan/pembaruan catatan. Ringkas agar use case tidak punya belasan parameter.
 *
 * @param extractedText teks hasil ekstraksi PDF atau transkrip YouTube (boleh diedit/diisi manual)
 */
public record NoteInput(
        String title,
        String courseName,
        String sessionLabel,
        StudyStatus studyStatus,
        String content,
        SourceType sourceType,
        String youtubeUrl,
        String extractedText,
        byte[] fileBytes,
        String fileName,
        String fileContentType
) {

    public static NoteInput text(String title, String courseName, String sessionLabel, StudyStatus status, String content) {
        return new NoteInput(title, courseName, sessionLabel, status, content,
                SourceType.NONE, null, null, null, null, null);
    }

    public NoteInput withFile(SourceType type, byte[] bytes, String name, String contentType) {
        return new NoteInput(title, courseName, sessionLabel, studyStatus, content,
                type, null, extractedText, bytes, name, contentType);
    }

    public NoteInput withYoutube(String url, String transcript) {
        return new NoteInput(title, courseName, sessionLabel, studyStatus, content,
                SourceType.YOUTUBE, url, transcript, null, null, null);
    }

    public NoteInput keepingSource(SourceType type, String editedExtractedText) {
        return new NoteInput(title, courseName, sessionLabel, studyStatus, content,
                type, null, editedExtractedText, null, null, null);
    }

    // Record dengan field array wajib meng-override equals/hashCode/toString agar isi array
    // dibandingkan berdasarkan nilainya, bukan referensinya (aturan Sonar java:S6218).

    @Override
    public boolean equals(Object other) {
        return other instanceof NoteInput that && Arrays.deepEquals(components(), that.components());
    }

    @Override
    public int hashCode() {
        return Arrays.deepHashCode(components());
    }

    @Override
    public String toString() {
        int fileSize = fileBytes == null ? 0 : fileBytes.length;
        return "NoteInput[title=" + title
                + ", courseName=" + courseName
                + ", sessionLabel=" + sessionLabel
                + ", studyStatus=" + studyStatus
                + ", sourceType=" + sourceType
                + ", youtubeUrl=" + youtubeUrl
                + ", fileBytes=" + fileSize
                + ", fileName=" + fileName
                + ", fileContentType=" + fileContentType + "]";
    }

    private Object[] components() {
        return new Object[]{title, courseName, sessionLabel, studyStatus, content, sourceType,
                youtubeUrl, extractedText, fileBytes, fileName, fileContentType};
    }
}
