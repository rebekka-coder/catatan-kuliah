package org.delcom.ifs25011springbootcatatankuliah.adapter.persistence.jdbc;

import org.delcom.ifs25011springbootcatatankuliah.domain.model.AdminNoteView;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.LectureNote;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.NoteStatus;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.Role;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JdbcRepositoriesH2Test {

    private JdbcUserRepository userRepository;
    private JdbcLectureNoteRepository noteRepository;

    @BeforeEach
    void setUp() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource();
        dataSource.setDriverClassName("org.h2.Driver");
        dataSource.setUrl("jdbc:h2:mem:jdbc_test_" + UUID.randomUUID()
                + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1");
        dataSource.setUsername("sa");
        dataSource.setPassword("");

        ResourceDatabasePopulator populator = new ResourceDatabasePopulator(new ClassPathResource("schema.sql"));
        populator.execute(dataSource);

        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        userRepository = new JdbcUserRepository(jdbcTemplate);
        noteRepository = new JdbcLectureNoteRepository(jdbcTemplate);
    }

    @Test
    void jdbcUserAndNoteCrudWorksOnH2PostgreSqlMode() {
        Instant now = Instant.now();
        User savedUser = userRepository.save(new User(
                null,
                UUID.randomUUID().toString(),
                "mhs1",
                "mhs1@del.ac.id",
                "Mahasiswa Satu",
                "hashed",
                Role.USER,
                null,
                now,
                now
        ));
        assertNotNull(savedUser.getId());
        assertTrue(userRepository.existsByUsername("MHS1"));
        assertTrue(userRepository.findByUsernameOrEmail("mhs1@del.ac.id").isPresent());

        LectureNote first = noteRepository.save(new LectureNote(
                null, savedUser.getId(), "Catatan 1", "PBO", 1, "2026-10-01",
                "Materi 1", "/uploads/notes/a.png", NoteStatus.DRAFT, null, now, now.plusSeconds(1)
        ));
        LectureNote second = noteRepository.save(new LectureNote(
                null, savedUser.getId(), "Catatan 2", "PBO", 2, "2026-10-08",
                "Materi 2", null, NoteStatus.PENTING, "Ringkasan AI", now.plusSeconds(5), now.plusSeconds(5)
        ));

        List<LectureNote> userNotes = noteRepository.findByUserIdOrderByCreatedAtDesc(savedUser.getId());
        assertEquals(2, userNotes.size());
        assertEquals(second.getId(), userNotes.get(0).getId());

        first.setTitle("Catatan 1 Revisi");
        first.setStatus(NoteStatus.SELESAI_DIPELAJARI);
        noteRepository.update(first);
        assertEquals("Catatan 1 Revisi", noteRepository.findById(first.getId()).orElseThrow().getTitle());

        List<AdminNoteView> adminViews = noteRepository.findAllWithAuthorOrderByCreatedAtDesc();
        assertEquals(2, adminViews.size());
        assertEquals("Mahasiswa Satu", adminViews.get(0).authorName());

        assertTrue(noteRepository.deleteByIdAndUserId(first.getId(), savedUser.getId()));
        assertFalse(noteRepository.deleteByIdAndUserId(second.getId(), savedUser.getId() + 999));
        assertEquals(1, noteRepository.findByUserIdOrderByCreatedAtDesc(savedUser.getId()).size());
    }
}
