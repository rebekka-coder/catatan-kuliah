package org.delcom.ifs25011springbootcatatankuliah.usecase;

import org.delcom.ifs25011springbootcatatankuliah.adapter.persistence.inmemory.InMemoryLectureNoteRepository;
import org.delcom.ifs25011springbootcatatankuliah.adapter.persistence.inmemory.InMemoryUserRepository;
import org.delcom.ifs25011springbootcatatankuliah.adapter.security.Pbkdf2PasswordHasher;
import org.delcom.ifs25011springbootcatatankuliah.domain.exception.DomainException;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.AdminNoteView;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.LectureNote;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.NoteStats;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.Role;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.SourceType;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.StudyStatus;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.User;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.FileStorage;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.LectureNoteRepository;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.PdfTextExtractor;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.YoutubeTranscriptPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.*;

class LectureNoteUseCaseCoverageTest {

    private InMemoryUserRepository users;
    private SwitchableRepository repository;
    private RecordingStorage storage;
    private LectureNoteUseCase useCase;
    private AuthUseCase auth;
    private String transcript = "  transkrip video  ";

    @BeforeEach
    void setUp() {
        users = new InMemoryUserRepository();
        repository = new SwitchableRepository(new InMemoryLectureNoteRepository(users));
        storage = new RecordingStorage();
        auth = new AuthUseCase(users, new Pbkdf2PasswordHasher());
        PdfTextExtractor pdf = bytes -> {
            if (bytes[0] == 9) throw new DomainException("PDF rusak");
            if (bytes[0] == 8) return null;
            return " hasil ekstraksi ";
        };
        YoutubeTranscriptPort youtube = id -> transcript;
        useCase = new LectureNoteUseCase(repository, storage, pdf, youtube);
    }

    @Test
    void readsAndFiltersNotesAndRestrictsAdminListing() {
        AuthSession alice = newUser("alice");
        AuthSession bob = newUser("bob");
        LectureNote text = useCase.createNote(alice, NoteInput.text(
                "Polimorfisme", "PBO", "Sesi 1", StudyStatus.PERLU_DIULANG, "override method"));
        useCase.createNote(alice, NoteInput.text(
                "Slide", "pbo", null, StudyStatus.BARU_DICATAT, "")
                .withFile(SourceType.PDF, new byte[]{1}, "slide.pdf", "application/pdf"));
        useCase.createNote(bob, NoteInput.text(
                "Video", "Basis Data", null, StudyStatus.SIAP_DIUJI, "")
                .withYoutube("https://youtu.be/dQw4w9WgXcQ", "subtitle"));
        User aliceUser = users.findById(alice.userId()).orElseThrow();
        aliceUser.setFullName("Alice Name");
        users.update(aliceUser);

        assertThrows(DomainException.class, () -> useCase.listMyNotes(null, null, null, null));
        assertThrows(DomainException.class, () -> useCase.listMyNotes(
                new AuthSession(null, null, null, null, null, null, null), null, null, null));
        assertEquals(2, useCase.listMyNotes(alice, null, null, null).size());
        assertEquals(2, useCase.listMyNotes(alice, "  ", " ", null).size());
        assertEquals(1, useCase.listMyNotes(alice, "OVERRIDE", null, null).size());
        assertEquals(1, useCase.listMyNotes(alice, "polimorfisme", null, null).size());
        assertEquals(1, useCase.listMyNotes(alice, "sesi 1", null, null).size());
        assertEquals(1, useCase.listMyNotes(alice, "ekstraksi", null, null).size());
        assertEquals(2, useCase.listMyNotes(alice, null, " PBO ", null).size());
        assertTrue(useCase.listMyNotes(alice, null, "PBO", StudyStatus.SIAP_DIUJI).isEmpty());
        assertEquals(1, useCase.listCourses(alice).size());
        NoteStats stats = useCase.getStats(alice);
        assertEquals(2, stats.totalNotes());
        assertEquals(1, stats.needReview());
        assertEquals(1, stats.courseCount());
        assertEquals(1, stats.pdfOrVideoCount());

        assertThrows(DomainException.class, () -> useCase.getMyNote(alice, null));
        assertThrows(DomainException.class, () -> useCase.getMyNote(alice, 999L));
        assertEquals(text.getId(), useCase.getMyNote(alice, text.getId()).getId());
        assertThrows(DomainException.class, () -> useCase.getMyNote(bob, text.getId()));

        assertThrows(DomainException.class, () -> useCase.listAllNotesForAdmin(alice, null, null));
        auth.ensureInitialAdmin("admin", "secret1");
        AuthSession admin = auth.login("admin", "secret1");
        List<AdminNoteView> all = useCase.listAllNotesForAdmin(admin, null, null);
        assertEquals(3, all.size());
        assertEquals(2, useCase.listAllNotesForAdmin(admin, "alice", null).size());
        assertEquals(2, useCase.listAllNotesForAdmin(admin, "Alice Name", null).size());
        assertEquals(1, useCase.listAllNotesForAdmin(admin, null, StudyStatus.SIAP_DIUJI).size());
        assertTrue(useCase.listAllNotesForAdmin(admin, "missing", null).isEmpty());
    }

    @Test
    void validatesAndCreatesEverySourceAndCleansFilesOnFailures() {
        AuthSession actor = newUser("writer");
        AuthSession admin = new AuthSession(actor.userId(), actor.uid(), actor.username(), actor.email(),
                actor.fullName(), Role.ADMIN, null);
        assertThrows(DomainException.class, () -> useCase.createNote(null, NoteInput.text(
                "T", "PBO", null, StudyStatus.BARU_DICATAT, "body")));
        assertThrows(DomainException.class, () -> useCase.createNote(admin, NoteInput.text(
                "T", "PBO", null, StudyStatus.BARU_DICATAT, "body")));
        assertThrows(DomainException.class, () -> useCase.createNote(actor, null));
        assertThrows(DomainException.class, () -> useCase.createNote(actor, NoteInput.text(
                " ", "PBO", null, StudyStatus.BARU_DICATAT, "body")));
        assertThrows(DomainException.class, () -> useCase.createNote(actor, new NoteInput(
                null, "PBO", null, StudyStatus.BARU_DICATAT, "body", SourceType.NONE,
                null, null, null, null, null)));
        assertThrows(DomainException.class, () -> useCase.createNote(actor, new NoteInput(
                "T", "PBO", null, StudyStatus.BARU_DICATAT, null, SourceType.NONE,
                null, null, null, null, null)));
        assertThrows(DomainException.class, () -> useCase.createNote(actor, NoteInput.text(
                "T", " ", null, StudyStatus.BARU_DICATAT, "body")));
        assertThrows(DomainException.class, () -> useCase.createNote(actor, new NoteInput(
                "T", null, null, StudyStatus.BARU_DICATAT, "body", SourceType.NONE,
                null, null, null, null, null)));
        assertThrows(DomainException.class, () -> useCase.createNote(actor, NoteInput.text(
                "T".repeat(256), "PBO", null, StudyStatus.BARU_DICATAT, "body")));
        assertThrows(DomainException.class, () -> useCase.createNote(actor, NoteInput.text(
                "T", "C".repeat(256), null, StudyStatus.BARU_DICATAT, "body")));
        assertThrows(DomainException.class, () -> useCase.createNote(actor, NoteInput.text(
                "T", "PBO", "S".repeat(101), StudyStatus.BARU_DICATAT, "body")));
        assertThrows(DomainException.class, () -> useCase.createNote(actor, NoteInput.text(
                "T", "PBO", null, null, "body")));
        assertThrows(DomainException.class, () -> useCase.createNote(actor, NoteInput.text(
                "T", "PBO", null, StudyStatus.BARU_DICATAT, " ")));

        assertThrows(DomainException.class, () -> useCase.createNote(actor, NoteInput.text(
                "PDF", "PBO", null, StudyStatus.BARU_DICATAT, "").keepingSource(SourceType.PDF, null)));
        assertThrows(DomainException.class, () -> useCase.createNote(actor, NoteInput.text(
                "PDF empty", "PBO", null, StudyStatus.BARU_DICATAT, "")
                .withFile(SourceType.PDF, new byte[0], "empty.pdf", "application/pdf")));
        assertThrows(DomainException.class, () -> useCase.createNote(actor, NoteInput.text(
                "Image", "PBO", null, StudyStatus.BARU_DICATAT, "").keepingSource(SourceType.IMAGE, null)));
        assertThrows(DomainException.class, () -> useCase.createNote(actor, NoteInput.text(
                "Video", "PBO", null, StudyStatus.BARU_DICATAT, "").withYoutube("invalid", "text")));
        assertThrows(DomainException.class, () -> useCase.createNote(actor, NoteInput.text(
                "Long", "PBO", null, StudyStatus.BARU_DICATAT, "")
                .withYoutube("https://youtu.be/dQw4w9WgXcQ", "x".repeat(LectureNoteUseCase.MAX_EXTRACTED_CHARS + 1))));

        LectureNote text = useCase.createNote(actor, NoteInput.text(
                "Text", "PBO", null, StudyStatus.BARU_DICATAT, "body"));
        assertEquals(SourceType.NONE, text.getSourceType());
        LectureNote defaultSource = useCase.createNote(actor, new NoteInput(
                "Default source", "PBO", null, StudyStatus.BARU_DICATAT, "body", null,
                null, null, null, null, null));
        assertEquals(SourceType.NONE, defaultSource.getSourceType());
        LectureNote youtube = useCase.createNote(actor, NoteInput.text(
                "Video", "PBO", null, StudyStatus.BARU_DICATAT, "")
                .withYoutube("https://youtu.be/dQw4w9WgXcQ", " "));
        assertEquals("https://www.youtube.com/watch?v=dQw4w9WgXcQ", youtube.getSourcePathOrUrl());
        assertNull(youtube.getExtractedContent());

        LectureNote pdf = useCase.createNote(actor, NoteInput.text(
                "PDF", "PBO", null, StudyStatus.BARU_DICATAT, "")
                .withFile(SourceType.PDF, new byte[]{8}, "file.pdf", "application/pdf"));
        assertNull(pdf.getExtractedContent());
        LectureNote image = useCase.createNote(actor, NoteInput.text(
                "Image", "PBO", null, StudyStatus.BARU_DICATAT, "")
                .withFile(SourceType.IMAGE, new byte[]{1}, "image.png", "image/png"));
        assertEquals(SourceType.IMAGE, image.getSourceType());
        assertEquals(5, useCase.getStats(actor).totalNotes());

        storage.mismatchExtension = true;
        assertThrows(DomainException.class, () -> useCase.createNote(actor, NoteInput.text(
                "Mismatch", "PBO", null, StudyStatus.BARU_DICATAT, "")
                .withFile(SourceType.PDF, new byte[]{1}, "file.pdf", "application/pdf")));
        assertTrue(storage.deletedPaths.size() > 0);
        storage.mismatchExtension = false;
        storage.nullPath = true;
        assertThrows(DomainException.class, () -> useCase.createNote(actor, NoteInput.text(
                "Null path", "PBO", null, StudyStatus.BARU_DICATAT, "")
                .withFile(SourceType.PDF, new byte[]{1}, "file.pdf", "application/pdf")));
        storage.nullPath = false;

        assertThrows(DomainException.class, () -> useCase.createNote(actor, NoteInput.text(
                "Bad PDF", "PBO", null, StudyStatus.BARU_DICATAT, "")
                .withFile(SourceType.PDF, new byte[]{9}, "bad.pdf", "application/pdf")));
        assertThrows(DomainException.class, () -> useCase.createNote(actor, NoteInput.text(
                "Wrong image ext", "PBO", null, StudyStatus.BARU_DICATAT, "")
                .withFile(SourceType.IMAGE, new byte[]{1}, "image.gif", "image/gif")));

        repository.failSave = true;
        assertThrows(IllegalStateException.class, () -> useCase.createNote(actor, NoteInput.text(
                "Rollback", "PBO", null, StudyStatus.BARU_DICATAT, "")
                .withFile(SourceType.IMAGE, new byte[]{1}, "rollback.png", "image/png")));
        assertTrue(storage.deletedPaths.stream().anyMatch(path -> path.endsWith(".png")));
        repository.failSave = false;
    }

    @Test
    void updatesAppendsDeletesAndHandlesYoutubeTranscriptErrors() {
        AuthSession actor = newUser("editor");
        AuthSession other = newUser("other");
        assertThrows(DomainException.class, () -> useCase.updateNote(actor, 1L, null));
        assertThrows(DomainException.class, () -> useCase.updateNote(actor, null, NoteInput.text(
                "T", "PBO", null, StudyStatus.BARU_DICATAT, "body")));

        LectureNote original = useCase.createNote(actor, NoteInput.text(
                "Original", "PBO", null, StudyStatus.BARU_DICATAT, "  body  "));
        assertThrows(DomainException.class, () -> useCase.updateNote(other, original.getId(), NoteInput.text(
                "Updated", "PBO", null, StudyStatus.BARU_DICATAT, "body")));
        assertThrows(DomainException.class, () -> useCase.updateNote(actor, 999L, NoteInput.text(
                "Updated", "PBO", null, StudyStatus.BARU_DICATAT, "body")));
        LectureNote appended = useCase.appendToNote(actor, original.getId(), null, " extra ");
        assertEquals("body\n\n## Tambahan\nextra", appended.getContent());
        assertThrows(DomainException.class, () -> useCase.appendToNote(actor, original.getId(), "H", " "));
        LectureNote blankBase = repository.save(new LectureNote(null, actor.userId(), "Blank", "PBO", null,
                StudyStatus.BARU_DICATAT, " ", SourceType.NONE, null, null, null, null));
        assertEquals("## Heading\ntext",
                useCase.appendToNote(actor, blankBase.getId(), " Heading ", "text").getContent());
        LectureNote blankBase2 = repository.save(new LectureNote(null, actor.userId(), "Blank 2", "PBO", null,
                StudyStatus.BARU_DICATAT, " ", SourceType.NONE, null, null, null, null));
        assertEquals("## Tambahan\ntext",
                useCase.appendToNote(actor, blankBase2.getId(), " ", "text").getContent());
        assertThrows(DomainException.class, () ->
                useCase.appendToNote(actor, blankBase.getId(), "Heading", null));

        LectureNote file = useCase.createNote(actor, NoteInput.text(
                "File", "PBO", null, StudyStatus.BARU_DICATAT, "")
                .withFile(SourceType.PDF, new byte[]{1}, "file.pdf", "application/pdf"));
        String oldFile = file.getSourcePathOrUrl();
        LectureNote kept = useCase.updateNote(actor, file.getId(), NoteInput.text(
                "File", "PBO", null, StudyStatus.BARU_DICATAT, "")
                .keepingSource(SourceType.PDF, "new extracted"));
        assertEquals(oldFile, kept.getSourcePathOrUrl());
        assertEquals("new extracted", kept.getExtractedContent());
        LectureNote keptOldText = useCase.updateNote(actor, file.getId(), NoteInput.text(
                "File", "PBO", null, StudyStatus.BARU_DICATAT, "").keepingSource(SourceType.PDF, null));
        assertEquals("new extracted", keptOldText.getExtractedContent());
        LectureNote imageFile = useCase.createNote(actor, NoteInput.text(
                "Image file", "PBO", null, StudyStatus.BARU_DICATAT, "")
                .withFile(SourceType.IMAGE, new byte[]{1}, "image.png", "image/png"));
        assertEquals(imageFile.getSourcePathOrUrl(),
                useCase.updateNote(actor, imageFile.getId(), NoteInput.text(
                        "Image file", "PBO", null, StudyStatus.BARU_DICATAT, "")
                        .keepingSource(SourceType.IMAGE, null)).getSourcePathOrUrl());
        useCase.deleteNote(actor, imageFile.getId());
        assertThrows(DomainException.class, () -> useCase.updateNote(actor, file.getId(), NoteInput.text(
                "File", "PBO", null, StudyStatus.BARU_DICATAT, "").keepingSource(SourceType.IMAGE, null)));
        LectureNote replaced = useCase.updateNote(actor, file.getId(), NoteInput.text(
                "File", "PBO", null, StudyStatus.BARU_DICATAT, "body"));
        assertEquals(SourceType.NONE, replaced.getSourceType());
        assertTrue(storage.deletedPaths.contains(oldFile));

        repository.failUpdate = true;
        assertThrows(IllegalStateException.class, () -> useCase.updateNote(actor, original.getId(), NoteInput.text(
                "New image", "PBO", null, StudyStatus.BARU_DICATAT, "")
                .withFile(SourceType.IMAGE, new byte[]{1}, "new.png", "image/png")));
        repository.failUpdate = false;

        assertThrows(DomainException.class, () -> useCase.deleteNote(actor, null));
        repository.failDelete = true;
        assertThrows(DomainException.class, () -> useCase.deleteNote(actor, original.getId()));
        repository.failDelete = false;
        useCase.deleteNote(actor, original.getId());

        assertThrows(DomainException.class, () -> useCase.fetchYoutubeTranscript(actor, "bad"));
        transcript = null;
        assertThrows(DomainException.class,
                () -> useCase.fetchYoutubeTranscript(actor, "https://youtu.be/dQw4w9WgXcQ"));
        transcript = " ";
        assertThrows(DomainException.class,
                () -> useCase.fetchYoutubeTranscript(actor, "https://youtu.be/dQw4w9WgXcQ"));
        transcript = "x".repeat(LectureNoteUseCase.MAX_EXTRACTED_CHARS + 1);
        assertThrows(DomainException.class,
                () -> useCase.fetchYoutubeTranscript(actor, "https://youtu.be/dQw4w9WgXcQ"));
        transcript = "  valid transcript  ";
        assertEquals("valid transcript",
                useCase.fetchYoutubeTranscript(actor, "https://youtu.be/dQw4w9WgXcQ"));
        assertThrows(DomainException.class, () -> useCase.fetchYoutubeTranscript(null, "bad"));
    }

    private AuthSession newUser(String username) {
        auth.register(username, username + "@example.test", username, "secret1");
        return auth.login(username, "secret1");
    }

    @Test
    void sourceTypeMatcherHandlesNullPdfImageAndUnsupportedSources() {
        assertFalse(useCase.matchesType(SourceType.PDF, null));
        assertTrue(useCase.matchesType(SourceType.PDF, "/x/file.PDF"));
        assertFalse(useCase.matchesType(SourceType.PDF, "/x/file.png"));
        assertTrue(useCase.matchesType(SourceType.IMAGE, "/x/file.jpeg"));
        assertFalse(useCase.matchesType(SourceType.IMAGE, "/x/file.gif"));
        assertFalse(useCase.matchesType(SourceType.NONE, "/x/file.png"));
    }

    @Test
    void searchesByCourseNameAndAdminSearchesByAuthorUsername() {
        auth.register("authoruser", "author@example.test", "Display Name", "secret1");
        AuthSession author = auth.login("authoruser", "secret1");
        users.save(new User(null, "adm", "admin", "admin@example.test",
                "Admin", "hash", Role.ADMIN, null, null, null));
        AuthSession admin = new AuthSession(users.findByUsername("admin").orElseThrow().getId(),
                "adm", "admin", "admin@example.test", "Admin", Role.ADMIN, null);

        useCase.createNote(author, NoteInput.text(
                "Judul Catatan", "Matakuliah Unik", null, StudyStatus.BARU_DICATAT, "isi catatan"));

        assertEquals(1, useCase.listMyNotes(author, "Matakuliah Unik", null, null).size());
        assertEquals(1, useCase.listAllNotesForAdmin(admin, "authoruser", null).size());
        assertEquals(0, useCase.listAllNotesForAdmin(admin, "tidak-ada", null).size());
    }

    private static class RecordingStorage implements FileStorage {
        private final Map<String, byte[]> files = new ConcurrentHashMap<>();
        private final List<String> deletedPaths = new java.util.ArrayList<>();
        private boolean mismatchExtension;
        private boolean nullPath;

        @Override
        public String saveFile(String folder, String filename, String type, byte[] bytes) {
            String extension = filename.substring(filename.lastIndexOf('.') + 1);
            if (mismatchExtension) extension = "png";
            if (nullPath) return null;
            String path = "/uploads/" + folder + "/stored." + extension;
            files.put(path, bytes);
            return path;
        }

        @Override
        public byte[] readFile(String path) {
            byte[] bytes = files.get(path);
            if (bytes == null) throw new DomainException("missing");
            return bytes;
        }

        @Override
        public void deleteFile(String path) {
            deletedPaths.add(path);
            if (path != null) files.remove(path);
        }
    }

    private static class SwitchableRepository implements LectureNoteRepository {
        private final LectureNoteRepository delegate;
        private boolean failSave;
        private boolean failUpdate;
        private boolean failDelete;

        private SwitchableRepository(LectureNoteRepository delegate) {
            this.delegate = delegate;
        }

        @Override
        public Optional<LectureNote> findById(Long id) {
            return delegate.findById(id);
        }

        @Override
        public List<LectureNote> findByUserIdOrderByCreatedAtDesc(Long userId) {
            return delegate.findByUserIdOrderByCreatedAtDesc(userId);
        }

        @Override
        public List<AdminNoteView> findAllWithAuthorOrderByCreatedAtDesc() {
            return delegate.findAllWithAuthorOrderByCreatedAtDesc();
        }

        @Override
        public LectureNote save(LectureNote note) {
            if (failSave) throw new IllegalStateException("save failed");
            return delegate.save(note);
        }

        @Override
        public LectureNote update(LectureNote note) {
            if (failUpdate) throw new IllegalStateException("update failed");
            return delegate.update(note);
        }

        @Override
        public boolean deleteByIdAndUserId(Long id, Long userId) {
            return !failDelete && delegate.deleteByIdAndUserId(id, userId);
        }
    }
}
