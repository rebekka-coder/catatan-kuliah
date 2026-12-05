package org.delcom.ifs25011springbootcatatankuliah.usecase;

import org.delcom.ifs25011springbootcatatankuliah.adapter.persistence.inmemory.InMemoryLectureNoteRepository;
import org.delcom.ifs25011springbootcatatankuliah.adapter.persistence.inmemory.InMemoryUserRepository;
import org.delcom.ifs25011springbootcatatankuliah.adapter.security.Pbkdf2PasswordHasher;
import org.delcom.ifs25011springbootcatatankuliah.domain.exception.DomainException;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.AdminNoteView;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.AiAssistMode;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.AiPreviewResult;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.LectureNote;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.NoteStatus;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.User;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.FileStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.*;

class InMemoryUseCaseTest {

    private InMemoryUserRepository userRepository;
    private InMemoryLectureNoteRepository noteRepository;
    private InMemoryFileStorage fileStorage;
    private AuthUseCase authUseCase;
    private ProfileUseCase profileUseCase;
    private LectureNoteUseCase noteUseCase;
    private AiAssistantUseCase aiUseCase;

    @BeforeEach
    void setUp() {
        userRepository = new InMemoryUserRepository();
        noteRepository = new InMemoryLectureNoteRepository(userRepository);
        fileStorage = new InMemoryFileStorage();
        Pbkdf2PasswordHasher hasher = new Pbkdf2PasswordHasher();

        authUseCase = new AuthUseCase(userRepository, hasher);
        profileUseCase = new ProfileUseCase(userRepository, hasher, fileStorage);
        noteUseCase = new LectureNoteUseCase(noteRepository, fileStorage);
        aiUseCase = new AiAssistantUseCase((courseName, rawInput, pdfBytes, mode) ->
                new AiPreviewResult(
                        "[" + mode.name() + "] " + courseName,
                        "Hasil mode " + mode.getLabel() + ": " + rawInput,
                        "Ringkasan mode " + mode.name(),
                        "1. Apa itu PBO?"
                ));
    }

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
                session,
                "Budi S.",
                "budi",
                "budi@del.ac.id",
                new byte[]{1, 2, 3},
                "avatar1.png",
                "image/png"
        );
        String firstAvatar = updated.getAvatarPath();
        assertNotNull(firstAvatar);
        assertTrue(fileStorage.exists(firstAvatar));

        User updatedAgain = profileUseCase.updateProfile(
                AuthSession.fromUser(updated),
                "Budi Santoso",
                "budi",
                "budi@del.ac.id",
                new byte[]{4, 5, 6},
                "avatar2.png",
                "image/png"
        );
        assertFalse(fileStorage.exists(firstAvatar));
        assertTrue(fileStorage.exists(updatedAgain.getAvatarPath()));

        profileUseCase.changePassword(AuthSession.fromUser(updatedAgain), "pass1234", "newpass99");
        assertThrows(DomainException.class, () -> authUseCase.login("budi", "pass1234"));
        assertNotNull(authUseCase.login("budi", "newpass99"));
    }

    @Test
    void lectureNoteCrudOwnershipAndAdminReadOnlyView() {
        authUseCase.register("u1", "u1@del.ac.id", "User Satu", "pass1234");
        authUseCase.register("u2", "u2@del.ac.id", "User Dua", "pass1234");
        authUseCase.ensureInitialAdmin("admin", "admin123");

        AuthSession s1 = authUseCase.login("u1", "pass1234");
        AuthSession s2 = authUseCase.login("u2", "pass1234");
        AuthSession admin = authUseCase.login("admin", "admin123");

        LectureNote n1 = noteUseCase.createNote(
                s1, "Inheritance Java", "PBO", 3, "2026-10-01",
                "Konsep extends dan polymorphism", NoteStatus.PENTING, null,
                new byte[]{10, 20}, "diagram.png", "image/png"
        );
        LectureNote n2 = noteUseCase.createNote(
                s1, "Normalisasi DB", "Basis Data", 4, "2026-10-05",
                "1NF, 2NF, 3NF", NoteStatus.DRAFT, "Ringkas",
                null, null, null
        );

        List<LectureNote> u1Notes = noteUseCase.listMyNotes(s1, null, null);
        assertEquals(2, u1Notes.size());
        assertEquals(n2.getId(), u1Notes.get(0).getId());

        assertEquals(1, noteUseCase.listMyNotes(s1, "Normalisasi", null).size());
        assertEquals(1, noteUseCase.listMyNotes(s1, null, NoteStatus.PENTING).size());

        assertThrows(DomainException.class, () ->
                noteUseCase.deleteNote(s2, n1.getId()));

        List<AdminNoteView> adminNotes = noteUseCase.listAllNotesForAdmin(admin, "User Satu", null);
        assertEquals(2, adminNotes.size());

        noteUseCase.deleteNote(s1, n1.getId());
        assertFalse(fileStorage.exists(n1.getAttachmentPath()));
        assertEquals(1, noteUseCase.listMyNotes(s1, null, null).size());
    }

    @Test
    void aiAssistantValidationAndPreview() {
        authUseCase.register("aiuser", "ai@del.ac.id", "AI User", "pass1234");
        AuthSession session = authUseCase.login("aiuser", "pass1234");

        assertThrows(DomainException.class, () ->
                aiUseCase.generatePreview(session, "PBO", "   ", null, AiAssistMode.SUMMARY_KEY_POINTS));

        AiPreviewResult summaryResult = aiUseCase.generatePreview(
                session, "PBO", "Enkapsulasi dan abstraksi", null, AiAssistMode.SUMMARY_KEY_POINTS
        );
        assertEquals("[SUMMARY_KEY_POINTS] PBO", summaryResult.suggestedTitle());

        AiPreviewResult analogyResult = aiUseCase.generatePreview(
                session, "PBO", "Polimorfisme", null, AiAssistMode.EVERYDAY_ANALOGY
        );
        assertEquals("[EVERYDAY_ANALOGY] PBO", analogyResult.suggestedTitle());
        assertTrue(analogyResult.structuredContent().contains("Analogi"));

        AiPreviewResult gapResult = aiUseCase.generatePreview(
                session, "PBO", "Inheritance hanya menyebutkan extends", null, AiAssistMode.GAP_DETECTOR
        );
        assertEquals("[GAP_DETECTOR] PBO", gapResult.suggestedTitle());
        assertTrue(gapResult.structuredContent().contains("Gap Detector"));

        AiPreviewResult defaultModeResult = aiUseCase.generatePreview(
                session, "PBO", "Interface", null, null
        );
        assertEquals("[SUMMARY_KEY_POINTS] PBO", defaultModeResult.suggestedTitle());
    }

    private static class InMemoryFileStorage implements FileStorage {
        private final Map<String, byte[]> files = new ConcurrentHashMap<>();

        @Override
        public String saveFile(String subfolder, String originalFilename, String contentType, byte[] data) {
            String path = "/uploads/" + subfolder + "/" + UUID.randomUUID() + ".bin";
            files.put(path, data);
            return path;
        }

        @Override
        public byte[] readFile(String relativeUrl) {
            return files.get(relativeUrl);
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
    }
}
