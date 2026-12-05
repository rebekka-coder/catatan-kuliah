package org.delcom.ifs25011springbootcatatankuliah.usecase;

import org.delcom.ifs25011springbootcatatankuliah.domain.exception.DomainException;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.AdminNoteView;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.LectureNote;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.NoteStatus;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.FileStorage;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.LectureNoteRepository;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

public class LectureNoteUseCase {

    private final LectureNoteRepository noteRepository;
    private final FileStorage fileStorage;

    public LectureNoteUseCase(LectureNoteRepository noteRepository, FileStorage fileStorage) {
        this.noteRepository = noteRepository;
        this.fileStorage = fileStorage;
    }

    public List<LectureNote> listMyNotes(AuthSession actor, String searchQuery, NoteStatus statusFilter) {
        requireActor(actor);
        List<LectureNote> notes = noteRepository.findByUserIdOrderByCreatedAtDesc(actor.userId());
        return notes.stream()
                .filter(note -> matchesFilter(note, searchQuery, statusFilter))
                .toList();
    }

    public List<AdminNoteView> listAllNotesForAdmin(AuthSession actor, String searchQuery, NoteStatus statusFilter) {
        requireActor(actor);
        if (!actor.isAdmin()) {
            throw new DomainException("Hanya admin yang dapat mengakses seluruh catatan pengguna.");
        }
        return noteRepository.findAllWithAuthorOrderByCreatedAtDesc().stream()
                .filter(item -> matchesFilter(item.note(), searchQuery, statusFilter)
                        || containsIgnoreCase(item.authorName(), searchQuery)
                        || containsIgnoreCase(item.authorUsername(), searchQuery))
                .toList();
    }

    public LectureNote createNote(
            AuthSession actor,
            String title,
            String courseName,
            int meetingNumber,
            String lectureDate,
            String content,
            NoteStatus status,
            String aiSummary,
            byte[] attachmentBytes,
            String attachmentFilename,
            String attachmentContentType
    ) {
        requireActor(actor);
        String cleanTitle = requireText(title, "Judul catatan wajib diisi.");
        String cleanCourse = requireText(courseName, "Nama mata kuliah wajib diisi.");
        String cleanContent = requireText(content, "Isi catatan wajib diisi.");
        String cleanDate = (lectureDate == null || lectureDate.isBlank())
                ? LocalDate.now().toString()
                : lectureDate.trim();

        String attachmentPath = null;
        if (attachmentBytes != null && attachmentBytes.length > 0) {
            attachmentPath = fileStorage.saveFile("notes", attachmentFilename, attachmentContentType, attachmentBytes);
        }

        Instant now = Instant.now();
        LectureNote note = new LectureNote(
                null,
                actor.userId(),
                cleanTitle,
                cleanCourse,
                meetingNumber > 0 ? meetingNumber : 1,
                cleanDate,
                cleanContent,
                attachmentPath,
                status != null ? status : NoteStatus.DRAFT,
                aiSummary != null && !aiSummary.isBlank() ? aiSummary.trim() : null,
                now,
                now
        );
        return noteRepository.save(note);
    }

    public LectureNote updateNote(
            AuthSession actor,
            Long noteId,
            String title,
            String courseName,
            int meetingNumber,
            String lectureDate,
            String content,
            NoteStatus status,
            String aiSummary,
            byte[] newAttachmentBytes,
            String newAttachmentFilename,
            String newAttachmentContentType,
            boolean removeAttachment
    ) {
        requireActor(actor);
        if (noteId == null) {
            throw new DomainException("ID catatan tidak valid.");
        }
        LectureNote existing = noteRepository.findById(noteId)
                .orElseThrow(() -> new DomainException("Catatan tidak ditemukan."));
        if (!existing.getUserId().equals(actor.userId())) {
            throw new DomainException("Anda tidak memiliki izin mengubah catatan ini.");
        }

        existing.setTitle(requireText(title, "Judul catatan wajib diisi."));
        existing.setCourseName(requireText(courseName, "Nama mata kuliah wajib diisi."));
        existing.setMeetingNumber(meetingNumber > 0 ? meetingNumber : 1);
        existing.setLectureDate((lectureDate == null || lectureDate.isBlank()) ? existing.getLectureDate() : lectureDate.trim());
        existing.setContent(requireText(content, "Isi catatan wajib diisi."));
        existing.setStatus(status != null ? status : NoteStatus.DRAFT);
        existing.setAiSummary(aiSummary != null && !aiSummary.isBlank() ? aiSummary.trim() : null);

        if (newAttachmentBytes != null && newAttachmentBytes.length > 0) {
            String newPath = fileStorage.saveFile("notes", newAttachmentFilename, newAttachmentContentType, newAttachmentBytes);
            String oldPath = existing.getAttachmentPath();
            existing.setAttachmentPath(newPath);
            if (oldPath != null && !oldPath.isBlank()) {
                fileStorage.deleteFile(oldPath);
            }
        } else if (removeAttachment && existing.getAttachmentPath() != null) {
            fileStorage.deleteFile(existing.getAttachmentPath());
            existing.setAttachmentPath(null);
        }

        existing.setUpdatedAt(Instant.now());
        return noteRepository.update(existing);
    }

    public void deleteNote(AuthSession actor, Long noteId) {
        requireActor(actor);
        if (noteId == null) {
            throw new DomainException("ID catatan tidak valid.");
        }
        LectureNote existing = noteRepository.findById(noteId)
                .orElseThrow(() -> new DomainException("Catatan tidak ditemukan."));
        if (!existing.getUserId().equals(actor.userId())) {
            throw new DomainException("Anda tidak memiliki izin menghapus catatan ini.");
        }
        boolean deleted = noteRepository.deleteByIdAndUserId(noteId, actor.userId());
        if (!deleted) {
            throw new DomainException("Gagal menghapus catatan.");
        }
        if (existing.getAttachmentPath() != null) {
            fileStorage.deleteFile(existing.getAttachmentPath());
        }
    }

    private void requireActor(AuthSession actor) {
        if (actor == null || actor.userId() == null) {
            throw new DomainException("Silakan login terlebih dahulu.");
        }
    }

    private String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new DomainException(message);
        }
        return value.trim();
    }

    private boolean matchesFilter(LectureNote note, String searchQuery, NoteStatus statusFilter) {
        if (statusFilter != null && note.getStatus() != statusFilter) {
            return false;
        }
        if (searchQuery == null || searchQuery.isBlank()) {
            return true;
        }
        return containsIgnoreCase(note.getTitle(), searchQuery)
                || containsIgnoreCase(note.getCourseName(), searchQuery)
                || containsIgnoreCase(note.getContent(), searchQuery);
    }

    private boolean containsIgnoreCase(String haystack, String needle) {
        if (haystack == null || needle == null || needle.isBlank()) {
            return false;
        }
        return haystack.toLowerCase(Locale.ROOT).contains(needle.trim().toLowerCase(Locale.ROOT));
    }
}
