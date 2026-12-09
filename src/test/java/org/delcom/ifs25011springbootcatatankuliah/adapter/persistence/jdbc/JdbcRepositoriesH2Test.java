package org.delcom.ifs25011springbootcatatankuliah.adapter.persistence.jdbc;

import org.delcom.ifs25011springbootcatatankuliah.domain.model.AdminNoteView;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.LectureNote;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.Role;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.SourceType;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.StudyStatus;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.jdbc.support.rowset.SqlRowSet;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JdbcRepositoriesH2Test {

    private DriverManagerDataSource dataSource;
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        dataSource = new DriverManagerDataSource();
        dataSource.setDriverClassName("org.h2.Driver");
        dataSource.setUrl("jdbc:h2:mem:jdbc_test_" + UUID.randomUUID()
                + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1");
        dataSource.setUsername("sa");
        dataSource.setPassword("");
        jdbcTemplate = new JdbcTemplate(dataSource);
    }

    private void runSchema() {
        new ResourceDatabasePopulator(new ClassPathResource("schema.sql")).execute(dataSource);
    }

    @Test
    void jdbcUserAndNoteCrudWorksWithNewSourceFields() {
        runSchema();
        JdbcUserRepository userRepository = new JdbcUserRepository(jdbcTemplate);
        JdbcLectureNoteRepository noteRepository = new JdbcLectureNoteRepository(jdbcTemplate);

        Instant now = Instant.now();
        User savedUser = userRepository.save(new User(
                null, UUID.randomUUID().toString(), "mhs1", "mhs1@del.ac.id", "Mahasiswa Satu",
                "hashed", Role.USER, null, now, now));
        assertNotNull(savedUser.getId());
        assertTrue(userRepository.existsByUsername("MHS1"));

        LectureNote pdf = noteRepository.save(new LectureNote(
                null, savedUser.getId(), "Slide PBO", "PBO", "Pertemuan 4", StudyStatus.PERLU_DIULANG,
                "", SourceType.PDF, "/uploads/notes/a.pdf", "teks hasil ekstraksi", now, now.plusSeconds(1)));
        LectureNote video = noteRepository.save(new LectureNote(
                null, savedUser.getId(), "Video DB", "Basis Data", null, StudyStatus.BARU_DICATAT,
                "catatan", SourceType.YOUTUBE, "https://www.youtube.com/watch?v=dQw4w9WgXcQ", null,
                now.plusSeconds(5), now.plusSeconds(5)));

        List<LectureNote> notes = noteRepository.findByUserIdOrderByCreatedAtDesc(savedUser.getId());
        assertEquals(2, notes.size());
        assertEquals(video.getId(), notes.get(0).getId());
        assertEquals(SourceType.YOUTUBE, notes.get(0).getSourceType());
        assertNull(notes.get(0).getSessionLabel());

        LectureNote loaded = noteRepository.findById(pdf.getId()).orElseThrow();
        assertEquals("Pertemuan 4", loaded.getSessionLabel());
        assertEquals(StudyStatus.PERLU_DIULANG, loaded.getStudyStatus());
        assertEquals(SourceType.PDF, loaded.getSourceType());
        assertEquals("/uploads/notes/a.pdf", loaded.getSourcePathOrUrl());
        assertEquals("teks hasil ekstraksi", loaded.getExtractedContent());

        loaded.setTitle("Slide PBO Revisi");
        loaded.setStudyStatus(StudyStatus.SIAP_DIUJI);
        loaded.setSourceType(SourceType.NONE);
        loaded.setSourcePathOrUrl(null);
        loaded.setExtractedContent(null);
        noteRepository.update(loaded);
        LectureNote reloaded = noteRepository.findById(pdf.getId()).orElseThrow();
        assertEquals("Slide PBO Revisi", reloaded.getTitle());
        assertEquals(StudyStatus.SIAP_DIUJI, reloaded.getStudyStatus());
        assertEquals(SourceType.NONE, reloaded.getSourceType());
        assertNull(reloaded.getExtractedContent());

        List<AdminNoteView> adminViews = noteRepository.findAllWithAuthorOrderByCreatedAtDesc();
        assertEquals(2, adminViews.size());
        assertEquals("Mahasiswa Satu", adminViews.get(0).authorName());

        assertTrue(noteRepository.deleteByIdAndUserId(pdf.getId(), savedUser.getId()));
        assertFalse(noteRepository.deleteByIdAndUserId(video.getId(), savedUser.getId() + 999));
        assertEquals(1, noteRepository.findByUserIdOrderByCreatedAtDesc(savedUser.getId()).size());
    }

    @Test
    void schemaCanRunRepeatedlyOnFreshDatabaseWithoutLeavingLegacyColumns() {
        runSchema();
        runSchema();
        assertFalse(columns().contains("meeting_number"));
        assertFalse(columns().contains("attachment_path"));
        assertTrue(columns().containsAll(List.of(
                "session_label", "study_status", "source_type", "source_path_or_url", "extracted_content")));
    }

    @Test
    void legacySchemaDataIsMigratedAndMigrationIsIdempotent() {
        jdbcTemplate.execute("CREATE TABLE users (id BIGSERIAL PRIMARY KEY, uid VARCHAR(64) NOT NULL UNIQUE, "
                + "username VARCHAR(100) NOT NULL UNIQUE, email VARCHAR(255) NOT NULL UNIQUE, "
                + "full_name VARCHAR(255) NOT NULL, password_hash VARCHAR(255) NOT NULL, "
                + "role VARCHAR(20) NOT NULL DEFAULT 'USER', avatar_path VARCHAR(512), "
                + "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, "
                + "updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP)");
        jdbcTemplate.execute("CREATE TABLE lecture_notes (id BIGSERIAL PRIMARY KEY, "
                + "user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE, title VARCHAR(255) NOT NULL, "
                + "course_name VARCHAR(255) NOT NULL, meeting_number INTEGER NOT NULL DEFAULT 1, "
                + "lecture_date VARCHAR(32) NOT NULL, content TEXT NOT NULL, attachment_path VARCHAR(512), "
                + "status VARCHAR(40) NOT NULL DEFAULT 'DRAFT', ai_summary TEXT, "
                + "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, "
                + "updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP)");
        jdbcTemplate.update("INSERT INTO users (uid, username, email, full_name, password_hash) "
                + "VALUES ('u', 'lama', 'lama@del.ac.id', 'Pengguna Lama', 'h')");
        Long userId = jdbcTemplate.queryForObject("SELECT id FROM users WHERE username = 'lama'", Long.class);

        String insert = "INSERT INTO lecture_notes (user_id, title, course_name, meeting_number, lecture_date, content, "
                + "attachment_path, status, ai_summary) VALUES (?, ?, 'PBO', ?, '2026-10-01', ?, ?, ?, ?)";
        jdbcTemplate.update(insert, userId, "Lama PDF", 5, "isi pdf", "/uploads/notes/x.pdf", "PENTING", null);
        jdbcTemplate.update(insert, userId, "Lama Gambar", 2, "isi gambar", "/uploads/notes/x.PNG", "SELESAI_DIPELAJARI", null);
        jdbcTemplate.update(insert, userId, "Lama Teks", 1, "isi teks", null, "DRAFT", "ringkasan lama");
        jdbcTemplate.update(insert, userId, "Lama Review", 3, "isi review", null, "PERLU_REVIEW", "");

        runSchema();
        runSchema();

        JdbcLectureNoteRepository repo = new JdbcLectureNoteRepository(jdbcTemplate);
        List<LectureNote> notes = repo.findByUserIdOrderByCreatedAtDesc(userId);
        assertEquals(4, notes.size());

        LectureNote pdf = byTitle(notes, "Lama PDF");
        assertEquals("Pertemuan 5", pdf.getSessionLabel());
        assertEquals(StudyStatus.PERLU_DIULANG, pdf.getStudyStatus());
        assertEquals(SourceType.PDF, pdf.getSourceType());
        assertEquals("/uploads/notes/x.pdf", pdf.getSourcePathOrUrl());

        LectureNote image = byTitle(notes, "Lama Gambar");
        assertEquals(SourceType.IMAGE, image.getSourceType());
        assertEquals(StudyStatus.SIAP_DIUJI, image.getStudyStatus());

        LectureNote text = byTitle(notes, "Lama Teks");
        assertEquals(SourceType.NONE, text.getSourceType());
        assertNull(text.getSourcePathOrUrl());
        assertEquals(StudyStatus.BARU_DICATAT, text.getStudyStatus());
        assertTrue(text.getContent().startsWith("isi teks"));
        assertTrue(text.getContent().contains("ringkasan lama"));

        LectureNote review = byTitle(notes, "Lama Review");
        assertEquals("isi review", review.getContent());
        assertEquals(StudyStatus.PERLU_DIULANG, review.getStudyStatus());

        assertFalse(columns().contains("lecture_date"));
        assertFalse(columns().contains("ai_summary"));
    }

    private LectureNote byTitle(List<LectureNote> notes, String title) {
        return notes.stream().filter(n -> n.getTitle().equals(title)).findFirst().orElseThrow();
    }

    private List<String> columns() {
        SqlRowSet rs = jdbcTemplate.queryForRowSet("SELECT * FROM lecture_notes");
        return Arrays.stream(rs.getMetaData().getColumnNames()).map(String::toLowerCase).toList();
    }
}
