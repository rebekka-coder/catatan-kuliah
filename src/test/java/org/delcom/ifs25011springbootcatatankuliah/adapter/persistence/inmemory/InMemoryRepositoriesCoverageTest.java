package org.delcom.ifs25011springbootcatatankuliah.adapter.persistence.inmemory;

import org.delcom.ifs25011springbootcatatankuliah.domain.model.LectureNote;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.Role;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.SourceType;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.StudyStatus;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.User;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class InMemoryRepositoriesCoverageTest {

    @Test
    void userRepositoryCoversNullLookupAndUpdatePaths() {
        InMemoryUserRepository users = new InMemoryUserRepository();
        assertTrue(users.findById(1L).isEmpty());
        assertTrue(users.findByUsername(null).isEmpty());
        assertTrue(users.findByEmail(null).isEmpty());
        assertTrue(users.findByUsernameOrEmail(null).isEmpty());
        assertFalse(users.existsByUsername("nobody"));
        assertFalse(users.existsByEmail("nobody@example.test"));
        assertEquals(0, users.count());
        assertThrows(IllegalArgumentException.class, () -> users.update(new User()));
        User unknownUser = new User();
        unknownUser.setId(999L);
        assertThrows(IllegalArgumentException.class, () -> users.update(unknownUser));

        User user = users.save(new User(null, "uid", "student", "student@example.test",
                "Student", "hash", Role.USER, null, null, null));
        assertNotNull(user.getCreatedAt());
        assertNotNull(user.getUpdatedAt());
        assertTrue(users.findByUsername("STUDENT").isPresent());
        assertTrue(users.findByEmail("STUDENT@example.test").isPresent());
        assertTrue(users.findByUsernameOrEmail("STUDENT").isPresent());
        assertTrue(users.existsByUsername("student"));
        assertTrue(users.existsByEmail("student@example.test"));
        user.setUpdatedAt(null);
        assertNotNull(users.update(user).getUpdatedAt());
        user.setUpdatedAt(java.time.Instant.now());
        assertNotNull(users.update(user).getUpdatedAt());
        assertEquals(1, users.findAllOrderByCreatedAtDesc().size());
        assertEquals(1, users.count());
    }

    @Test
    void noteRepositoryCopiesAndGuardsUpdatesAndDeletion() {
        InMemoryUserRepository users = new InMemoryUserRepository();
        InMemoryLectureNoteRepository notes = new InMemoryLectureNoteRepository(users);
        assertTrue(notes.findById(1L).isEmpty());
        assertTrue(notes.findByUserIdOrderByCreatedAtDesc(1L).isEmpty());
        assertTrue(notes.findAllWithAuthorOrderByCreatedAtDesc().isEmpty());
        assertFalse(notes.deleteByIdAndUserId(1L, 1L));
        assertThrows(IllegalArgumentException.class, () -> notes.update(new LectureNote()));
        LectureNote unknownNote = new LectureNote();
        unknownNote.setId(999L);
        assertThrows(IllegalArgumentException.class, () -> notes.update(unknownNote));

        LectureNote note = notes.save(new LectureNote(null, 99L, "Title", "PBO", null,
                StudyStatus.BARU_DICATAT, "body", SourceType.NONE, null, null, null, null));
        assertNotNull(note.getCreatedAt());
        assertNotNull(note.getUpdatedAt());
        assertEquals("Tidak diketahui", notes.findAllWithAuthorOrderByCreatedAtDesc().get(0).authorName());
        assertEquals("-", notes.findAllWithAuthorOrderByCreatedAtDesc().get(0).authorUsername());
        assertEquals("-", notes.findAllWithAuthorOrderByCreatedAtDesc().get(0).authorEmail());
        note.setUpdatedAt(null);
        assertNotNull(notes.update(note).getUpdatedAt());
        note.setUpdatedAt(java.time.Instant.now());
        assertNotNull(notes.update(note).getUpdatedAt());
        assertTrue(notes.deleteByIdAndUserId(note.getId(), 99L));

        User author = users.save(new User(null, "u", "author", "author@example.test",
                "Author", "hash", Role.USER, null, null, null));
        LectureNote authored = notes.save(new LectureNote(null, author.getId(), "Authored", "PBO", null,
                null, null, null, null, null, null, null));
        assertEquals("Author", notes.findAllWithAuthorOrderByCreatedAtDesc().get(0).authorName());
        assertEquals("Authored", notes.findByUserIdOrderByCreatedAtDesc(author.getId()).get(0).getTitle());
        assertFalse(notes.deleteByIdAndUserId(authored.getId(), author.getId() + 1));
    }
}
