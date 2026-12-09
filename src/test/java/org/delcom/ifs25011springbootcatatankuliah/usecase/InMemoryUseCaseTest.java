package org.delcom.ifs25011springbootcatatankuliah.usecase;

import org.delcom.ifs25011springbootcatatankuliah.adapter.persistence.inmemory.InMemoryLectureNoteRepository;
import org.delcom.ifs25011springbootcatatankuliah.adapter.persistence.inmemory.InMemoryUserRepository;
import org.delcom.ifs25011springbootcatatankuliah.adapter.security.Pbkdf2PasswordHasher;
import org.delcom.ifs25011springbootcatatankuliah.domain.exception.DomainException;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.AdminNoteView;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.AiAssistMode;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.AiPreviewResult;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.AiRequest;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.LectureNote;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.NoteStats;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.SourceType;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.StudyStatus;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.User;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.FileStorage;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.PdfTextExtractor;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.YoutubeTranscriptPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.*;

class InMemoryUseCaseTest {

    private static final String YT_URL = "https://youtu.be/dQw4w9WgXcQ";
    private static final String YT_CANONICAL = "https://www.youtube.com/watch?v=dQw4w9WgXcQ";

    private InMemoryUserRepository userRepository;
    private InMemoryLectureNoteRepository noteRepository;
    private InMemoryFileStorage fileStorage;
    private AuthUseCase authUseCase;
    private ProfileUseCase profileUseCase;
    private LectureNoteUseCase noteUseCase;
    private AiAssistantUseCase aiUseCase;
    private RecordingAi ai;

    @BeforeEach
    void setUp() {
        userRepository = new InMemoryUserRepository();
        noteRepository = new InMemoryLectureNoteRepository(userRepository);
        fileStorage = new InMemoryFileStorage();
        Pbkdf2PasswordHasher hasher = new Pbkdf2PasswordHasher();

        PdfTextExtractor extractor = bytes -> {
            String text = new String(bytes, StandardCharsets.UTF_8);
            if (text.equals("rusak")) {
                throw new DomainException("File PDF tidak dapat dibaca.");
            }
            return text;
        };
        YoutubeTranscriptPort transcripts = videoId -> {
            if (videoId.equals("dQw4w9WgXcQ")) {
                return "  transkrip otomatis video  ";
            }
            throw new DomainException("Video ini tidak menyediakan subtitle.");
        };
        ai = new RecordingAi();

        authUseCase = new AuthUseCase(userRepository, hasher);
        profileUseCase = new ProfileUseCase(userRepository, hasher, fileStorage);
        noteUseCase = new LectureNoteUseCase(noteRepository, fileStorage, extractor, transcripts);
        aiUseCase = new AiAssistantUseCase(ai, noteRepository, fileStorage);
    }

    // ---------------------------------------------------------------- akun

    @Test
    void registerLoginAndAdminAuthorization() {
        User alice = authUseCase.register("alice", "alice@del.ac.id", "Alice Mahasiswa", "secret123");
        assertNotNull(alice.getId());

        assertThrows(DomainException.class, () ->
                authUseCase.register("alice", "other@del.ac.id", "Duplicate", "secret123"));

        AuthSession session = authUseCase.login("alice@del.ac.id", "secret123");
        assertEquals("alice", session.username());
        assertFalse(session.isAdmin());

        assertThrows(DomainException.class, () -> authUseCase.login("alice", "wrongpass"));
        assertThrows(DomainException.class, () -> authUseCase.listAllUsers(session));

        authUseCase.ensureInitialAdmin("rootadmin", "adminpass");
        AuthSession adminSession = authUseCase.login("rootadmin", "adminpass");
        assertTrue(adminSession.isAdmin());
        assertEquals(2, authUseCase.listAllUsers(adminSession).size());
    }

    @Test
    void profileUpdateAvatarReplacementAndPasswordChange() {
        authUseCase.register("budi", "budi@del.ac.id", "Budi Santoso", "pass1234");
        AuthSession session = authUseCase.login("budi", "pass1234");

        User updated = profileUseCase.updateProfile(
                session, "Budi S.", "budi", "budi@del.ac.id", new byte[]{1, 2, 3}, "avatar1.png", "image/png");
        String firstAvatar = updated.getAvatarPath();
        assertNotNull(firstAvatar);
        assertTrue(fileStorage.exists(firstAvatar));

        User updatedAgain = profileUseCase.updateProfile(
                AuthSession.fromUser(updated), "Budi Santoso", "budi", "budi@del.ac.id",
                new byte[]{4, 5, 6}, "avatar2.png", "image/png");
        assertFalse(fileStorage.exists(firstAvatar));
        assertTrue(fileStorage.exists(updatedAgain.getAvatarPath()));

        profileUseCase.changePassword(AuthSession.fromUser(updatedAgain), "pass1234", "newpass99");
        assertThrows(DomainException.class, () -> authUseCase.login("budi", "pass1234"));
        assertNotNull(authUseCase.login("budi", "newpass99"));
    }

    // ----------------------------------------------------- 4 jenis sumber

    @Test
    void createsNotesFromEveryKindOfSource() {
        AuthSession s = newUser("mhs");

        LectureNote text = noteUseCase.createNote(s, NoteInput.text(
                "  Inheritance  ", "PBO", " Pertemuan 3 ", StudyStatus.BARU_DICATAT, "extends dan super"));
        assertEquals("Inheritance", text.getTitle());
        assertEquals("Pertemuan 3", text.getSessionLabel());
        assertEquals(SourceType.NONE, text.getSourceType());
        assertNull(text.getSourcePathOrUrl());

        LectureNote pdf = noteUseCase.createNote(s, NoteInput.text(
                "Slide Polimorfisme", "PBO", "Pertemuan 4", StudyStatus.PERLU_DIULANG, "")
                .withFile(SourceType.PDF, "polimorfisme dan enkapsulasi".getBytes(StandardCharsets.UTF_8),
                        "slide.pdf", "application/pdf"));
        assertEquals(SourceType.PDF, pdf.getSourceType());
        assertTrue(pdf.getSourcePathOrUrl().endsWith(".pdf"));
        assertTrue(fileStorage.exists(pdf.getSourcePathOrUrl()));
        assertEquals("polimorfisme dan enkapsulasi", pdf.getExtractedContent());
        assertEquals("", pdf.getContent());

        LectureNote image = noteUseCase.createNote(s, NoteInput.text(
                "Diagram ERD", "Basis Data", "Praktikum 2", StudyStatus.SIAP_DIUJI, "foto papan tulis")
                .withFile(SourceType.IMAGE, new byte[]{1, 2, 3}, "papan.png", "image/png"));
        assertEquals(SourceType.IMAGE, image.getSourceType());
        assertEquals("PNG", image.sourceBadgeLabel());
        assertNull(image.getExtractedContent());

        LectureNote video = noteUseCase.createNote(s, NoteInput.text(
                "Video Normalisasi", "Basis Data", null, StudyStatus.BARU_DICATAT, "")
                .withYoutube(YT_URL, "transkrip manual"));
        assertEquals(SourceType.YOUTUBE, video.getSourceType());
        assertEquals(YT_CANONICAL, video.getSourcePathOrUrl());
        assertEquals("transkrip manual", video.getExtractedContent());
        assertEquals("dQw4w9WgXcQ", video.youtubeVideoId().orElseThrow());
        assertNull(video.getSessionLabel());
    }

    @Test
    void searchFiltersAndDashboardStats() {
        AuthSession s = newUser("mhs");
        seedFourNotes(s);

        assertEquals(4, noteUseCase.listMyNotes(s, null, null, null).size());
        assertEquals("Video Normalisasi", noteUseCase.listMyNotes(s, null, null, null).get(0).getTitle());

        // pencarian menjangkau teks ekstraksi PDF dan transkrip YouTube
        assertEquals(1, noteUseCase.listMyNotes(s, "enkapsulasi", null, null).size());
        assertEquals(1, noteUseCase.listMyNotes(s, "TRANSKRIP manual", null, null).size());
        assertEquals(1, noteUseCase.listMyNotes(s, "praktikum 2", null, null).size());

        assertEquals(2, noteUseCase.listMyNotes(s, null, "basis data", null).size());
        assertEquals(1, noteUseCase.listMyNotes(s, null, null, StudyStatus.PERLU_DIULANG).size());
        assertEquals(1, noteUseCase.listMyNotes(s, null, "BASIS DATA", StudyStatus.SIAP_DIUJI).size());
        assertEquals(0, noteUseCase.listMyNotes(s, null, "PBO", StudyStatus.SIAP_DIUJI).size());

        assertEquals(List.of("Basis Data", "PBO"), noteUseCase.listCourses(s));

        NoteStats stats = noteUseCase.getStats(s);
        assertEquals(4, stats.totalNotes());
        assertEquals(1, stats.needReview());
        assertEquals(2, stats.courseCount());
        assertEquals(2, stats.pdfOrVideoCount());

        AuthSession other = newUser("lain");
        assertEquals(0, noteUseCase.getStats(other).totalNotes());
        assertTrue(noteUseCase.listMyNotes(other, null, null, null).isEmpty());
    }

    // ------------------------------------------------------ hak akses

    @Test
    void ownershipIsEnforcedAndAdminIsReadOnly() {
        AuthSession u1 = newUser("u1");
        AuthSession u2 = newUser("u2");
        authUseCase.ensureInitialAdmin("admin", "admin123");
        AuthSession admin = authUseCase.login("admin", "admin123");

        LectureNote note = noteUseCase.createNote(u1, NoteInput.text("Catatan", "PBO", null,
                StudyStatus.BARU_DICATAT, "isi").withFile(SourceType.IMAGE, new byte[]{1}, "a.jpg", "image/jpeg"));
        NoteInput edit = NoteInput.text("Hack", "PBO", null, StudyStatus.BARU_DICATAT, "isi");

        assertThrows(DomainException.class, () -> noteUseCase.deleteNote(u2, note.getId()));
        assertThrows(DomainException.class, () -> noteUseCase.updateNote(u2, note.getId(), edit));
        assertThrows(DomainException.class, () -> noteUseCase.getMyNote(u2, note.getId()));
        assertThrows(DomainException.class, () -> noteUseCase.appendToNote(u2, note.getId(), "x", "y"));
        assertThrows(DomainException.class, () -> aiUseCase.generateForNote(u2, note.getId(), null));

        // admin hanya boleh membaca
        assertThrows(DomainException.class, () -> noteUseCase.createNote(admin, edit));
        assertThrows(DomainException.class, () -> noteUseCase.updateNote(admin, note.getId(), edit));
        assertThrows(DomainException.class, () -> noteUseCase.deleteNote(admin, note.getId()));
        assertThrows(DomainException.class, () -> noteUseCase.appendToNote(admin, note.getId(), "x", "y"));
        assertThrows(DomainException.class, () -> noteUseCase.fetchYoutubeTranscript(admin, YT_URL));
        assertThrows(DomainException.class, () -> aiUseCase.generateForNote(admin, note.getId(), null));
        assertThrows(DomainException.class, () -> noteUseCase.listAllNotesForAdmin(u1, null, null));

        List<AdminNoteView> byAuthorName = noteUseCase.listAllNotesForAdmin(admin, "User u1", null);
        assertEquals(1, byAuthorName.size());
        assertEquals("User u1", byAuthorName.get(0).authorName());
        assertTrue(noteUseCase.listAllNotesForAdmin(admin, "tidak-ada-yang-cocok", null).isEmpty());
        assertEquals(1, noteUseCase.listAllNotesForAdmin(admin, "u1", null).size());
        assertEquals(1, noteUseCase.listAllNotesForAdmin(admin, null, StudyStatus.BARU_DICATAT).size());
        assertEquals(0, noteUseCase.listAllNotesForAdmin(admin, "u1", StudyStatus.SIAP_DIUJI).size());

        // catatan tetap utuh
        assertEquals("Catatan", noteUseCase.getMyNote(u1, note.getId()).getTitle());
        assertTrue(fileStorage.exists(note.getSourcePathOrUrl()));
    }

    // ------------------------------------------------- siklus file sumber

    @Test
    void changingOrRemovingSourceCleansUpOldFiles() {
        AuthSession s = newUser("mhs");
        NoteInput base = NoteInput.text("Slide", "PBO", null, StudyStatus.BARU_DICATAT, "");
        LectureNote note = noteUseCase.createNote(s,
                base.withFile(SourceType.PDF, "versi satu".getBytes(StandardCharsets.UTF_8), "a.pdf", "application/pdf"));
        String firstPath = note.getSourcePathOrUrl();

        // ganti file PDF
        LectureNote replaced = noteUseCase.updateNote(s, note.getId(),
                base.withFile(SourceType.PDF, "versi dua".getBytes(StandardCharsets.UTF_8), "b.pdf", "application/pdf"));
        assertFalse(fileStorage.exists(firstPath));
        assertTrue(fileStorage.exists(replaced.getSourcePathOrUrl()));
        assertEquals("versi dua", replaced.getExtractedContent());

        // ubah hanya teks ekstraksi: file tetap
        LectureNote edited = noteUseCase.updateNote(s, note.getId(), base.keepingSource(SourceType.PDF, "teks sudah dikoreksi"));
        assertEquals(replaced.getSourcePathOrUrl(), edited.getSourcePathOrUrl());
        assertEquals("teks sudah dikoreksi", edited.getExtractedContent());

        // simpan tanpa menyentuh teks ekstraksi: teks lama dipertahankan
        LectureNote untouched = noteUseCase.updateNote(s, note.getId(), base.keepingSource(SourceType.PDF, null));
        assertEquals("teks sudah dikoreksi", untouched.getExtractedContent());

        // pindah ke YouTube: file PDF dihapus
        LectureNote video = noteUseCase.updateNote(s, note.getId(), base.withYoutube(YT_URL, null));
        assertFalse(fileStorage.exists(replaced.getSourcePathOrUrl()));
        assertEquals(SourceType.YOUTUBE, video.getSourceType());
        assertNull(video.getExtractedContent());

        // kembali ke teks biasa
        LectureNote plain = noteUseCase.updateNote(s, note.getId(),
                NoteInput.text("Slide", "PBO", null, StudyStatus.SIAP_DIUJI, "ringkasan sendiri"));
        assertEquals(SourceType.NONE, plain.getSourceType());
        assertNull(plain.getSourcePathOrUrl());
        assertEquals(StudyStatus.SIAP_DIUJI, plain.getStudyStatus());

        // hapus catatan bergambar membersihkan file
        LectureNote image = noteUseCase.createNote(s,
                base.withFile(SourceType.IMAGE, new byte[]{9}, "x.jpg", "image/jpeg"));
        assertTrue(fileStorage.exists(image.getSourcePathOrUrl()));
        noteUseCase.deleteNote(s, image.getId());
        assertFalse(fileStorage.exists(image.getSourcePathOrUrl()));
        assertEquals(0, fileStorage.count());
    }

    @Test
    void invalidSourcesAreRejectedWithoutLeavingFiles() {
        AuthSession s = newUser("mhs");
        NoteInput base = NoteInput.text("Judul", "PBO", null, StudyStatus.BARU_DICATAT, "");

        assertThrows(DomainException.class, () -> noteUseCase.createNote(s, base.keepingSource(SourceType.PDF, null)));
        assertThrows(DomainException.class, () -> noteUseCase.createNote(s, base.keepingSource(SourceType.IMAGE, null)));
        assertThrows(DomainException.class, () -> noteUseCase.createNote(s, base.withYoutube("bukan url", null)));
        assertThrows(DomainException.class, () -> noteUseCase.createNote(s,
                base.withYoutube("https://example.com/watch?v=dQw4w9WgXcQ", null)));

        // jenis file tidak cocok dengan pilihan
        assertThrows(DomainException.class, () -> noteUseCase.createNote(s,
                base.withFile(SourceType.IMAGE, new byte[]{1}, "salah.pdf", "application/pdf")));
        assertThrows(DomainException.class, () -> noteUseCase.createNote(s,
                base.withFile(SourceType.PDF, new byte[]{1}, "salah.png", "image/png")));

        // ekstraksi gagal
        assertThrows(DomainException.class, () -> noteUseCase.createNote(s,
                base.withFile(SourceType.PDF, "rusak".getBytes(StandardCharsets.UTF_8), "r.pdf", "application/pdf")));

        // validasi isian dasar
        assertThrows(DomainException.class, () -> noteUseCase.createNote(s,
                NoteInput.text("  ", "PBO", null, StudyStatus.BARU_DICATAT, "isi")));
        assertThrows(DomainException.class, () -> noteUseCase.createNote(s,
                NoteInput.text("Judul", " ", null, StudyStatus.BARU_DICATAT, "isi")));
        assertThrows(DomainException.class, () -> noteUseCase.createNote(s,
                NoteInput.text("Judul", "PBO", null, StudyStatus.BARU_DICATAT, "   ")));
        assertThrows(DomainException.class, () -> noteUseCase.createNote(s,
                NoteInput.text("Judul", "PBO", null, null, "isi")));
        assertThrows(DomainException.class, () -> noteUseCase.createNote(s,
                NoteInput.text("x".repeat(256), "PBO", null, StudyStatus.BARU_DICATAT, "isi")));
        assertThrows(DomainException.class, () -> noteUseCase.createNote(s,
                base.withYoutube(YT_URL, "x".repeat(LectureNoteUseCase.MAX_EXTRACTED_CHARS + 1))));

        assertEquals(0, fileStorage.count());
        assertTrue(noteUseCase.listMyNotes(s, null, null, null).isEmpty());
    }

    @Test
    void failedUpdateKeepsExistingSourceIntact() {
        AuthSession s = newUser("mhs");
        NoteInput base = NoteInput.text("Slide", "PBO", null, StudyStatus.BARU_DICATAT, "");
        LectureNote note = noteUseCase.createNote(s,
                base.withFile(SourceType.PDF, "asli".getBytes(StandardCharsets.UTF_8), "a.pdf", "application/pdf"));

        assertThrows(DomainException.class, () -> noteUseCase.updateNote(s, note.getId(),
                base.withFile(SourceType.PDF, "rusak".getBytes(StandardCharsets.UTF_8), "b.pdf", "application/pdf")));
        assertThrows(DomainException.class, () -> noteUseCase.updateNote(s, note.getId(),
                base.keepingSource(SourceType.IMAGE, null)));

        LectureNote after = noteUseCase.getMyNote(s, note.getId());
        assertEquals(note.getSourcePathOrUrl(), after.getSourcePathOrUrl());
        assertEquals("asli", after.getExtractedContent());
        assertEquals(1, fileStorage.count());
    }

    // ------------------------------------------------ YouTube & tambahan

    @Test
    void youtubeTranscriptFetchWithManualFallback() {
        AuthSession s = newUser("mhs");
        assertEquals("transkrip otomatis video", noteUseCase.fetchYoutubeTranscript(s, YT_URL));

        DomainException noCaption = assertThrows(DomainException.class,
                () -> noteUseCase.fetchYoutubeTranscript(s, "https://youtu.be/AAAAAAAAAAA"));
        assertTrue(noCaption.getMessage().contains("subtitle"));
        assertThrows(DomainException.class, () -> noteUseCase.fetchYoutubeTranscript(s, "bukan url"));

        // gagal otomatis -> transkrip manual tetap bisa disimpan
        LectureNote note = noteUseCase.createNote(s, NoteInput.text("Video", "PBO", null, StudyStatus.BARU_DICATAT, "")
                .withYoutube("https://youtu.be/AAAAAAAAAAA", "ditempel manual"));
        assertEquals("ditempel manual", note.getExtractedContent());
    }

    @Test
    void appendToNoteKeepsOriginalContent() {
        AuthSession s = newUser("mhs");
        LectureNote note = noteUseCase.createNote(s,
                NoteInput.text("Catatan", "PBO", null, StudyStatus.BARU_DICATAT, "isi asli"));

        LectureNote appended = noteUseCase.appendToNote(s, note.getId(), "Ringkasan", "poin AI");
        assertEquals("isi asli\n\n## Ringkasan\npoin AI", appended.getContent());
        assertEquals(StudyStatus.BARU_DICATAT, appended.getStudyStatus());
        assertThrows(DomainException.class, () -> noteUseCase.appendToNote(s, note.getId(), "Ringkasan", "  "));

        LectureNote empty = noteUseCase.createNote(s, NoteInput.text("Video", "PBO", null, StudyStatus.BARU_DICATAT, "")
                .withYoutube(YT_URL, null));
        assertEquals("## Analogi\nisi", noteUseCase.appendToNote(s, empty.getId(), "Analogi", "isi").getContent());
    }

    // ------------------------------------------------------- asisten AI

    @Test
    void aiAssistantBuildsRequestFromNoteAndNeverSavesAnything() {
        AuthSession s = newUser("mhs");
        LectureNote note = noteUseCase.createNote(s, NoteInput.text(
                "Polimorfisme", "PBO", "Pertemuan 4", StudyStatus.PERLU_DIULANG, "catatan sendiri")
                .withFile(SourceType.PDF, "teks dari pdf".getBytes(StandardCharsets.UTF_8), "s.pdf", "application/pdf"));

        AiPreviewResult preview = aiUseCase.generateForNote(s, note.getId(), AiAssistMode.ANALOGY);
        assertEquals("Analogi: Polimorfisme", preview.suggestedTitle());
        assertEquals("Hasil ANALOGY", preview.content());
        assertEquals(note.getId(), preview.noteId());
        assertEquals(AiAssistMode.ANALOGY, preview.mode());

        AiRequest sent = ai.last;
        assertEquals("PBO", sent.courseName());
        assertEquals("Pertemuan 4", sent.sessionLabel());
        assertEquals("catatan sendiri", sent.noteContent());
        assertEquals("teks dari pdf", sent.extractedContent());
        assertFalse(sent.hasImage());

        // null -> mode default; catatan asli tidak berubah
        assertEquals("Ringkasan: Polimorfisme", aiUseCase.generateForNote(s, note.getId(), null).suggestedTitle());
        LectureNote unchanged = noteUseCase.getMyNote(s, note.getId());
        assertEquals("catatan sendiri", unchanged.getContent());
        assertEquals(note.getUpdatedAt(), unchanged.getUpdatedAt());
    }

    @Test
    void aiAssistantSendsImageBytesAndValidatesMaterial() {
        AuthSession s = newUser("mhs");

        LectureNote image = noteUseCase.createNote(s, NoteInput.text("Diagram", "Basis Data", null,
                StudyStatus.BARU_DICATAT, "").withFile(SourceType.IMAGE, new byte[]{7, 8, 9}, "d.png", "image/png"));
        aiUseCase.generateForNote(s, image.getId(), AiAssistMode.GAP_CHECK);
        assertTrue(ai.last.hasImage());
        assertArrayEquals(new byte[]{7, 8, 9}, ai.last.imageBytes());
        assertEquals("image/png", ai.last.imageMimeType());

        LectureNote jpg = noteUseCase.createNote(s, NoteInput.text("Foto", "Basis Data", null,
                StudyStatus.BARU_DICATAT, "").withFile(SourceType.IMAGE, new byte[]{1}, "f.jpg", "image/jpeg"));
        aiUseCase.generateForNote(s, jpg.getId(), AiAssistMode.SUMMARY_TOPICS);
        assertEquals("image/jpeg", ai.last.imageMimeType());

        LectureNote bareVideo = noteUseCase.createNote(s, NoteInput.text("Video", "PBO", null,
                StudyStatus.BARU_DICATAT, "").withYoutube(YT_URL, null));
        DomainException noTranscript = assertThrows(DomainException.class,
                () -> aiUseCase.generateForNote(s, bareVideo.getId(), AiAssistMode.SUMMARY_TOPICS));
        assertTrue(noTranscript.getMessage().contains("transkrip"));

        LectureNote withTranscript = noteUseCase.updateNote(s, bareVideo.getId(), NoteInput.text(
                "Video", "PBO", null, StudyStatus.BARU_DICATAT, "").withYoutube(YT_URL, "isi transkrip"));
        assertNotNull(aiUseCase.generateForNote(s, withTranscript.getId(), AiAssistMode.SUMMARY_TOPICS));

        assertThrows(DomainException.class, () -> aiUseCase.generateForNote(s, null, null));
        assertThrows(DomainException.class, () -> aiUseCase.generateForNote(s, 9999L, null));
        assertThrows(DomainException.class, () -> aiUseCase.generateForNote(null, image.getId(), null));
    }

    @Test
    void aiFailuresSurfaceAsFriendlyDomainErrors() {
        AuthSession s = newUser("mhs");
        LectureNote note = noteUseCase.createNote(s,
                NoteInput.text("Catatan", "PBO", null, StudyStatus.BARU_DICATAT, "isi"));

        ai.failWith = new DomainException("Asisten AI belum aktif: isi OPENAI_KEY pada file .env.");
        DomainException ex = assertThrows(DomainException.class,
                () -> aiUseCase.generateForNote(s, note.getId(), AiAssistMode.SUMMARY_TOPICS));
        assertTrue(ex.getMessage().contains("OPENAI_KEY"));

        ai.failWith = null;
        ai.blank = true;
        assertThrows(DomainException.class, () -> aiUseCase.generateForNote(s, note.getId(), null));
    }

    @Test
    void aiAssistantRejectsInvalidActorOwnershipAndUnreadableOrMissingMaterials() {
        AuthSession owner = newUser("owner");
        AuthSession another = newUser("another");
        LectureNote note = noteUseCase.createNote(owner,
                NoteInput.text("Catatan", "PBO", null, StudyStatus.BARU_DICATAT, "isi"));
        assertThrows(DomainException.class, () -> aiUseCase.generateForNote(null, note.getId(), null));
        assertThrows(DomainException.class, () -> aiUseCase.generateForNote(
                new AuthSession(null, null, null, null, null, null, null), note.getId(), null));
        assertThrows(DomainException.class, () -> aiUseCase.generateForNote(
                another, note.getId(), null));
        assertThrows(DomainException.class, () -> aiUseCase.generateForNote(
                new AuthSession(owner.userId(), owner.uid(), owner.username(), owner.email(),
                        owner.fullName(), org.delcom.ifs25011springbootcatatankuliah.domain.model.Role.ADMIN, null),
                note.getId(), null));

        LectureNote image = noteUseCase.createNote(owner, NoteInput.text(
                "Diagram", "PBO", null, StudyStatus.BARU_DICATAT, "")
                .withFile(SourceType.IMAGE, new byte[]{1}, "diagram.png", "image/png"));
        fileStorage.deleteFile(image.getSourcePathOrUrl());
        assertThrows(DomainException.class,
                () -> aiUseCase.generateForNote(owner, image.getId(), null));

        LectureNote blank = noteRepository.save(new LectureNote(null, owner.userId(), "Kosong", "PBO", null,
                StudyStatus.BARU_DICATAT, " ", SourceType.NONE, null, null, null, null));
        assertThrows(DomainException.class, () -> aiUseCase.generateForNote(owner, blank.getId(), null));
        String emptyImagePath = "/uploads/notes/empty.png";
        fileStorage.files.put(emptyImagePath, new byte[0]);
        LectureNote emptyImage = noteRepository.save(new LectureNote(null, owner.userId(), "Empty image", "PBO", null,
                StudyStatus.BARU_DICATAT, " ", SourceType.IMAGE, emptyImagePath, null, null, null));
        assertThrows(DomainException.class, () -> aiUseCase.generateForNote(owner, emptyImage.getId(), null));

        LectureNote longTitle = noteRepository.save(new LectureNote(null, owner.userId(), "T".repeat(255), "PBO", null,
                StudyStatus.BARU_DICATAT, "body", SourceType.NONE, null, null, null, null));
        assertEquals(255, aiUseCase.generateForNote(owner, longTitle.getId(), null).suggestedTitle().length());
        ai.nullResult = true;
        assertThrows(DomainException.class, () -> aiUseCase.generateForNote(owner, note.getId(), null));
    }

    // -------------------------------------------------------------- util

    private AuthSession newUser(String username) {
        authUseCase.register(username, username + "@del.ac.id", "User " + username, "pass1234");
        return authUseCase.login(username, "pass1234");
    }

    private void seedFourNotes(AuthSession s) {
        noteUseCase.createNote(s, NoteInput.text("Inheritance", "PBO", "Pertemuan 3",
                StudyStatus.BARU_DICATAT, "extends dan super"));
        noteUseCase.createNote(s, NoteInput.text("Slide Polimorfisme", "PBO", "Pertemuan 4",
                StudyStatus.PERLU_DIULANG, "").withFile(SourceType.PDF,
                "polimorfisme dan enkapsulasi".getBytes(StandardCharsets.UTF_8), "slide.pdf", "application/pdf"));
        noteUseCase.createNote(s, NoteInput.text("Diagram ERD", "Basis Data", "Praktikum 2",
                StudyStatus.SIAP_DIUJI, "foto papan tulis").withFile(SourceType.IMAGE, new byte[]{1}, "erd.jpg", "image/jpeg"));
        noteUseCase.createNote(s, NoteInput.text("Video Normalisasi", "Basis Data", null,
                StudyStatus.BARU_DICATAT, "").withYoutube(YT_URL, "transkrip manual"));
    }

    private static class RecordingAi implements org.delcom.ifs25011springbootcatatankuliah.domain.port.AiAssistantPort {
        AiRequest last;
        DomainException failWith;
        boolean blank;
        boolean nullResult;

        @Override
        public String generate(AiRequest request) {
            last = request;
            if (failWith != null) {
                throw failWith;
            }
            if (nullResult) {
                return null;
            }
            return blank ? "  " : "Hasil " + request.mode().name();
        }
    }

    private static class InMemoryFileStorage implements FileStorage {
        private final Map<String, byte[]> files = new ConcurrentHashMap<>();

        @Override
        public String saveFile(String subfolder, String originalFilename, String contentType, byte[] data) {
            String ext = originalFilename != null && originalFilename.contains(".")
                    ? originalFilename.substring(originalFilename.lastIndexOf('.') + 1).toLowerCase()
                    : "bin";
            String path = "/uploads/" + subfolder + "/" + UUID.randomUUID() + "." + ext;
            files.put(path, data);
            return path;
        }

        @Override
        public byte[] readFile(String relativeUrl) {
            byte[] data = files.get(relativeUrl);
            if (data == null) {
                throw new DomainException("File tidak ditemukan.");
            }
            return data;
        }

        @Override
        public void deleteFile(String relativeUrl) {
            if (relativeUrl != null) {
                files.remove(relativeUrl);
            }
        }

        boolean exists(String relativeUrl) {
            return relativeUrl != null && files.containsKey(relativeUrl);
        }

        int count() {
            return files.size();
        }
    }
}
