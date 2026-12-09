package org.delcom.ifs25011springbootcatatankuliah.domain.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class DomainModelsCoverageTest {

    @Test
    void enumsExposeLabelsAndHandleDatabaseValues() {
        assertEquals(Role.USER, Role.fromString(null));
        assertEquals(Role.USER, Role.fromString(" "));
        assertEquals(Role.ADMIN, Role.fromString(" admin "));
        assertEquals(StudyStatus.BARU_DICATAT, StudyStatus.fromString(null));
        assertEquals(StudyStatus.BARU_DICATAT, StudyStatus.fromString(" "));
        assertEquals(StudyStatus.PERLU_DIULANG, StudyStatus.fromString(" perlu_diulang "));
        assertEquals("Siap Diuji", StudyStatus.SIAP_DIUJI.getLabel());
        assertEquals(SourceType.NONE, SourceType.fromString(""));
        assertEquals(SourceType.NONE, SourceType.fromString(null));
        assertEquals(SourceType.IMAGE, SourceType.fromString("image"));
        assertEquals("Teks", SourceType.NONE.getLabel());
        assertTrue(SourceType.PDF.isFile());
        assertTrue(SourceType.IMAGE.isFile());
        assertFalse(SourceType.NONE.isFile());
        assertFalse(SourceType.YOUTUBE.isFile());
        assertEquals(3, AiAssistMode.values().length);
        for (AiAssistMode mode : AiAssistMode.values()) {
            assertFalse(mode.getLabel().isBlank());
            assertFalse(mode.getDescription().isBlank());
            assertFalse(mode.getShortLabel().isBlank());
        }
        assertThrows(IllegalArgumentException.class, () -> Role.fromString("unknown"));
        assertThrows(IllegalArgumentException.class, () -> StudyStatus.fromString("unknown"));
        assertThrows(IllegalArgumentException.class, () -> SourceType.fromString("unknown"));
    }

    @Test
    void aiRequestReportsOptionalContentAndImages() {
        AiRequest empty = new AiRequest("PBO", null, "Judul", null, " ", SourceType.NONE,
                null, null, null);
        assertFalse(empty.hasImage());
        assertFalse(empty.hasNoteContent());
        assertFalse(empty.hasExtractedContent());

        AiRequest withContent = new AiRequest("PBO", null, "Judul", " catatan ", "transkrip",
                SourceType.YOUTUBE, new byte[]{1}, "image/png", AiAssistMode.GAP_CHECK);
        assertTrue(withContent.hasImage());
        assertTrue(withContent.hasNoteContent());
        assertTrue(withContent.hasExtractedContent());

        AiRequest blankValues = new AiRequest("PBO", " ", "Judul", "", null, SourceType.NONE,
                new byte[0], null, null);
        assertFalse(blankValues.hasImage());
        assertFalse(blankValues.hasNoteContent());
        assertFalse(blankValues.hasExtractedContent());
    }

    @Test
    void userDefaultsNullRoleAndImplementsValueIdentityAndMutableFields() {
        User user = new User();
        user.setRole(null);
        assertEquals(Role.USER, user.getRole());
        user.setRole(Role.ADMIN);
        assertTrue(user.isAdmin());
        user.setRole(Role.USER);
        user.setId(7L);
        user.setUid("uid");
        user.setUsername("name");
        user.setEmail("mail@example.test");
        user.setFullName("Full Name");
        user.setPasswordHash("hash");
        user.setAvatarPath("/avatar.png");
        Instant now = Instant.now();
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        assertAll(
                () -> assertEquals(7L, user.getId()),
                () -> assertEquals("uid", user.getUid()),
                () -> assertEquals("name", user.getUsername()),
                () -> assertEquals("mail@example.test", user.getEmail()),
                () -> assertEquals("Full Name", user.getFullName()),
                () -> assertEquals("hash", user.getPasswordHash()),
                () -> assertEquals("/avatar.png", user.getAvatarPath()),
                () -> assertEquals(now, user.getCreatedAt()),
                () -> assertEquals(now, user.getUpdatedAt()),
                () -> assertFalse(user.isAdmin())
        );
        User same = new User(7L, "uid", null, null, null, null, Role.ADMIN, null, null, null);
        assertEquals(user, same);
        assertEquals(user, user);
        assertEquals(user.hashCode(), same.hashCode());
        assertNotEquals(user, new User(8L, "uid", null, null, null, null, null, null, null, null));
        assertNotEquals(user, null);
        assertNotEquals(user, "user");
        assertTrue(same.isAdmin());
        assertNotEquals(new User(null, "a", null, null, null, null, null, null, null, null),
                new User(null, "b", null, null, null, null, null, null, null, null));
    }

    @Test
    void lectureNoteDefaultsAndSourceHelpersCoverAllBranches() {
        LectureNote note = new LectureNote();
        assertEquals(StudyStatus.BARU_DICATAT, note.getStudyStatus());
        assertEquals(SourceType.NONE, note.getSourceType());
        assertEquals("", note.getContent());

        note.setStudyStatus(null);
        note.setContent(null);
        note.setSourceType(null);
        assertEquals(StudyStatus.BARU_DICATAT, note.getStudyStatus());
        assertEquals("", note.getContent());
        assertEquals(SourceType.NONE, note.getSourceType());

        Instant now = Instant.now();
        LectureNote full = new LectureNote(1L, 3L, "T", "PBO", "Sesi", StudyStatus.SIAP_DIUJI,
                "isi", SourceType.IMAGE, "/uploads/notes/foto.PNG", "teks", now, now);
        assertTrue(full.isImage());
        assertFalse(full.isPdf());
        assertFalse(full.isYoutube());
        assertTrue(full.hasExtractedContent());
        assertEquals("PNG", full.sourceBadgeLabel());
        assertFalse(full.youtubeVideoId().isPresent());
        full.setSourceType(SourceType.YOUTUBE);
        full.setSourcePathOrUrl("https://youtu.be/dQw4w9WgXcQ");
        assertTrue(full.isYoutube());
        assertEquals("dQw4w9WgXcQ", full.youtubeVideoId().orElseThrow());
        full.setExtractedContent(" ");
        assertFalse(full.hasExtractedContent());
        assertTrue(full.youtubeVideoId().isPresent());
        full.setSourcePathOrUrl("invalid");
        assertTrue(full.youtubeVideoId().isEmpty());
        full.setSourceType(SourceType.PDF);
        assertFalse(full.isImage());
        assertTrue(full.isPdf());
        assertEquals("PDF", full.sourceBadgeLabel());
        LectureNote imageWithoutPath = new LectureNote(3L, 3L, "Image", "PBO", null,
                StudyStatus.BARU_DICATAT, "", SourceType.IMAGE, null, null, now, now);
        assertEquals("JPG", imageWithoutPath.sourceBadgeLabel());
        imageWithoutPath.setSourcePathOrUrl("/uploads/notes/photo.jpg");
        assertEquals("JPG", imageWithoutPath.sourceBadgeLabel());
        assertEquals(full, full);

        full.setId(5L);
        full.setUserId(6L);
        full.setTitle("title");
        full.setCourseName("course");
        full.setSessionLabel("label");
        full.setStudyStatus(StudyStatus.PERLU_DIULANG);
        full.setContent("body");
        full.setSourcePathOrUrl("file.pdf");
        full.setExtractedContent("extracted");
        full.setCreatedAt(now);
        full.setUpdatedAt(now);
        assertAll(
                () -> assertEquals(5L, full.getId()),
                () -> assertEquals(6L, full.getUserId()),
                () -> assertEquals("title", full.getTitle()),
                () -> assertEquals("course", full.getCourseName()),
                () -> assertEquals("label", full.getSessionLabel()),
                () -> assertEquals(StudyStatus.PERLU_DIULANG, full.getStudyStatus()),
                () -> assertEquals("body", full.getContent()),
                () -> assertEquals("file.pdf", full.getSourcePathOrUrl()),
                () -> assertEquals("extracted", full.getExtractedContent()),
                () -> assertEquals(now, full.getCreatedAt()),
                () -> assertEquals(now, full.getUpdatedAt())
        );
        LectureNote sameId = new LectureNote(5L, 100L, null, null, null, null, null, null, null, null, null, null);
        assertEquals(full, sameId);
        assertEquals(full.hashCode(), sameId.hashCode());
        assertNotEquals(full, new LectureNote(4L, 6L, null, null, null, null, null, null, null, null, null, null));
        assertNotEquals(full, null);
        assertNotEquals(full, "note");
        assertEquals(new LectureNote(null, null, null, null, null, null, null, null, null, null, null, null),
                new LectureNote(null, 9L, null, null, null, null, null, null, null, null, null, null));
    }

    @Test
    void youtubeUrlParsingCoversUnsupportedAndMalformedShapes() {
        assertTrue(YoutubeLinks.extractVideoId("https://[broken").isEmpty());
        assertTrue(YoutubeLinks.extractVideoId("https:///watch?v=dQw4w9WgXcQ").isEmpty());
        assertTrue(YoutubeLinks.extractVideoId("https://example.test/a/b").isEmpty());
        assertTrue(YoutubeLinks.extractVideoId("https://youtu.be/").isEmpty());
        assertTrue(YoutubeLinks.extractVideoId("https://youtu.be/dQw4w9WgXcQextra").isEmpty());
        assertTrue(YoutubeLinks.extractVideoId("https://youtube.com/watch?x=y").isEmpty());
        assertTrue(YoutubeLinks.extractVideoId("https://youtube.com/watch?v").isEmpty());
        assertTrue(YoutubeLinks.extractVideoId("https://youtube.com/embed/").isEmpty());
        assertTrue(YoutubeLinks.extractVideoId("https://music.youtube.com/v/dQw4w9WgXcQ").isPresent());
        assertTrue(YoutubeLinks.extractVideoId("https://youtube-nocookie.com/shorts/dQw4w9WgXcQ").isPresent());
    }
}
