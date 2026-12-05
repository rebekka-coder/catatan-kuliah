package org.delcom.ifs25011springbootcatatankuliah.domain.model;

public record AdminNoteView(
        LectureNote note,
        String authorName,
        String authorUsername,
        String authorEmail
) {
}
