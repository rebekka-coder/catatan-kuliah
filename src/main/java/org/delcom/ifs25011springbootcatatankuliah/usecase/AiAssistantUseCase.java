package org.delcom.ifs25011springbootcatatankuliah.usecase;

import org.delcom.ifs25011springbootcatatankuliah.domain.exception.DomainException;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.AiAssistMode;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.AiPreviewResult;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.AiRequest;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.LectureNote;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.SourceType;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.AiAssistantPort;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.FileStorage;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.LectureNoteRepository;

import java.util.Locale;

public class AiAssistantUseCase {

    private final AiAssistantPort aiAssistantPort;
    private final LectureNoteRepository noteRepository;
    private final FileStorage fileStorage;

    public AiAssistantUseCase(
            AiAssistantPort aiAssistantPort,
            LectureNoteRepository noteRepository,
            FileStorage fileStorage
    ) {
        this.aiAssistantPort = aiAssistantPort;
        this.noteRepository = noteRepository;
        this.fileStorage = fileStorage;
    }

    /**
     * Membuat pratinjau hasil AI untuk satu catatan. Tidak menyimpan apa pun ke database.
     */
    public AiPreviewResult generateForNote(AuthSession actor, Long noteId, AiAssistMode mode) {
        LectureNote note = loadAnalyzableNote(actor, noteId);
        AiAssistMode safeMode = mode != null ? mode : AiAssistMode.SUMMARY_TOPICS;

        byte[] imageBytes = null;
        String imageMime = null;
        if (note.getSourceType() == SourceType.IMAGE) {
            imageBytes = readImage(note);
            imageMime = imageMimeOf(note);
        }

        requireMaterial(note, imageBytes != null && imageBytes.length > 0);

        AiRequest request = new AiRequest(
                note.getCourseName(),
                note.getSessionLabel(),
                note.getTitle(),
                note.getContent(),
                note.getExtractedContent(),
                note.getSourceType(),
                imageBytes,
                imageMime,
                safeMode
        );
        String result = aiAssistantPort.generate(request);
        if (result == null || result.isBlank()) {
            throw new DomainException("AI tidak mengembalikan hasil. Silakan coba lagi.");
        }

        return new AiPreviewResult(note.getId(), safeMode, previewTitle(safeMode, note), result.trim());
    }

    private LectureNote loadAnalyzableNote(AuthSession actor, Long noteId) {
        if (actor == null || actor.userId() == null) {
            throw new DomainException("Silakan login terlebih dahulu.");
        }
        if (actor.isAdmin()) {
            throw new DomainException("Akun admin hanya dapat melihat data (read-only).");
        }
        if (noteId == null) {
            throw new DomainException("Pilih catatan yang ingin dianalisis terlebih dahulu.");
        }
        LectureNote note = noteRepository.findById(noteId)
                .orElseThrow(() -> new DomainException("Catatan tidak ditemukan."));
        if (!note.getUserId().equals(actor.userId())) {
            throw new DomainException("Anda tidak memiliki izin menganalisis catatan ini.");
        }
        return note;
    }

    private byte[] readImage(LectureNote note) {
        try {
            return fileStorage.readFile(note.getSourcePathOrUrl());
        } catch (DomainException e) {
            throw new DomainException("Gambar materi tidak dapat dibaca. Unggah ulang gambar pada catatan ini.", e);
        }
    }

    private static String imageMimeOf(LectureNote note) {
        return note.getSourcePathOrUrl().toLowerCase(Locale.ROOT).endsWith(".png") ? "image/png" : "image/jpeg";
    }

    private static void requireMaterial(LectureNote note, boolean hasImage) {
        boolean hasText = !note.getContent().isBlank() || note.hasExtractedContent();
        if (hasText || hasImage) {
            return;
        }
        if (note.getSourceType() == SourceType.YOUTUBE) {
            throw new DomainException(
                    "Video ini belum punya transkrip. Ambil atau tempel transkrip pada catatan, lalu coba lagi.");
        }
        throw new DomainException(
                "Catatan ini belum punya materi untuk dianalisis. Tambahkan isi catatan, PDF, gambar, atau transkrip.");
    }

    private static String previewTitle(AiAssistMode mode, LectureNote note) {
        String title = mode.getShortLabel() + ": " + note.getTitle();
        return title.length() > 255 ? title.substring(0, 255) : title;
    }
}
