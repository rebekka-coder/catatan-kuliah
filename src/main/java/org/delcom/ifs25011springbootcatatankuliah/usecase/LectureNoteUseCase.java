package org.delcom.ifs25011springbootcatatankuliah.usecase;

import org.delcom.ifs25011springbootcatatankuliah.domain.exception.DomainException;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.AdminNoteView;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.LectureNote;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.NoteStats;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.SourceType;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.StudyStatus;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.YoutubeLinks;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.FileStorage;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.LectureNoteRepository;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.PdfTextExtractor;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.YoutubeTranscriptPort;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

public class LectureNoteUseCase {

    static final int MAX_EXTRACTED_CHARS = 200_000;
    private static final int MAX_TITLE = 255;
    private static final int MAX_COURSE = 255;
    private static final int MAX_SESSION = 100;

    private final LectureNoteRepository noteRepository;
    private final FileStorage fileStorage;
    private final PdfTextExtractor pdfTextExtractor;
    private final YoutubeTranscriptPort transcriptPort;

    public LectureNoteUseCase(
            LectureNoteRepository noteRepository,
            FileStorage fileStorage,
            PdfTextExtractor pdfTextExtractor,
            YoutubeTranscriptPort transcriptPort
    ) {
        this.noteRepository = noteRepository;
        this.fileStorage = fileStorage;
        this.pdfTextExtractor = pdfTextExtractor;
        this.transcriptPort = transcriptPort;
    }

    // ------------------------------------------------------------------ baca

    public List<LectureNote> listMyNotes(AuthSession actor, String searchQuery, String courseFilter, StudyStatus statusFilter) {
        requireActor(actor);
        return noteRepository.findByUserIdOrderByCreatedAtDesc(actor.userId()).stream()
                .filter(note -> matches(note, searchQuery, courseFilter, statusFilter))
                .toList();
    }

    public List<String> listCourses(AuthSession actor) {
        requireActor(actor);
        Set<String> courses = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        noteRepository.findByUserIdOrderByCreatedAtDesc(actor.userId())
                .forEach(note -> courses.add(note.getCourseName()));
        return List.copyOf(courses);
    }

    public NoteStats getStats(AuthSession actor) {
        requireActor(actor);
        List<LectureNote> notes = noteRepository.findByUserIdOrderByCreatedAtDesc(actor.userId());
        long needReview = notes.stream().filter(n -> n.getStudyStatus() == StudyStatus.PERLU_DIULANG).count();
        long courses = notes.stream()
                .map(n -> n.getCourseName().trim().toLowerCase(Locale.ROOT))
                .distinct()
                .count();
        long materials = notes.stream()
                .filter(n -> n.getSourceType() == SourceType.PDF || n.getSourceType() == SourceType.YOUTUBE)
                .count();
        return new NoteStats(notes.size(), needReview, courses, materials);
    }

    public LectureNote getMyNote(AuthSession actor, Long noteId) {
        requireActor(actor);
        return ownedNote(actor, noteId, "Anda tidak memiliki izin membuka catatan ini.");
    }

    public List<AdminNoteView> listAllNotesForAdmin(AuthSession actor, String searchQuery, StudyStatus statusFilter) {
        requireActor(actor);
        if (!actor.isAdmin()) {
            throw new DomainException("Hanya admin yang dapat mengakses seluruh catatan pengguna.");
        }
        return noteRepository.findAllWithAuthorOrderByCreatedAtDesc().stream()
                .filter(item -> statusFilter == null || item.note().getStudyStatus() == statusFilter)
                .filter(item -> matches(item.note(), searchQuery, null, null)
                        || containsIgnoreCase(item.authorName(), searchQuery)
                        || containsIgnoreCase(item.authorUsername(), searchQuery))
                .toList();
    }

    // ----------------------------------------------------------------- tulis

    public LectureNote createNote(AuthSession actor, NoteInput input) {
        requireWriter(actor);
        if (input == null) {
            throw new DomainException("Data catatan tidak boleh kosong.");
        }
        CleanFields fields = validate(input);
        SourceData source = resolveSource(input, null);

        Instant now = Instant.now();
        LectureNote note = new LectureNote(
                null,
                actor.userId(),
                fields.title(),
                fields.courseName(),
                fields.sessionLabel(),
                input.studyStatus(),
                fields.content(),
                source.type(),
                source.pathOrUrl(),
                source.extracted(),
                now,
                now
        );
        try {
            return noteRepository.save(note);
        } catch (RuntimeException e) {
            fileStorage.deleteFile(source.newFilePath());
            throw e;
        }
    }

    public LectureNote updateNote(AuthSession actor, Long noteId, NoteInput input) {
        requireWriter(actor);
        if (input == null) {
            throw new DomainException("Data catatan tidak boleh kosong.");
        }
        LectureNote existing = ownedNote(actor, noteId, "Anda tidak memiliki izin mengubah catatan ini.");
        CleanFields fields = validate(input);
        SourceData source = resolveSource(input, existing);

        String oldFile = existing.getSourceType().isFile() ? existing.getSourcePathOrUrl() : null;

        existing.setTitle(fields.title());
        existing.setCourseName(fields.courseName());
        existing.setSessionLabel(fields.sessionLabel());
        existing.setStudyStatus(input.studyStatus());
        existing.setContent(fields.content());
        existing.setSourceType(source.type());
        existing.setSourcePathOrUrl(source.pathOrUrl());
        existing.setExtractedContent(source.extracted());
        existing.setUpdatedAt(Instant.now());

        LectureNote saved;
        try {
            saved = noteRepository.update(existing);
        } catch (RuntimeException e) {
            fileStorage.deleteFile(source.newFilePath());
            throw e;
        }
        if (oldFile != null && !oldFile.equals(source.pathOrUrl())) {
            fileStorage.deleteFile(oldFile);
        }
        return saved;
    }

    /**
     * Menambahkan teks (misalnya hasil AI yang sudah disetujui) di bawah isi catatan tanpa menghapus isi lama.
     */
    public LectureNote appendToNote(AuthSession actor, Long noteId, String heading, String text) {
        requireWriter(actor);
        LectureNote existing = ownedNote(actor, noteId, "Anda tidak memiliki izin mengubah catatan ini.");
        String addition = requireText(text, "Teks yang akan ditambahkan tidak boleh kosong.");
        String title = (heading == null || heading.isBlank()) ? "Tambahan" : heading.trim();

        String base = existing.getContent();
        String merged = (base.isBlank() ? "" : base.stripTrailing() + "\n\n")
                + "## " + title + "\n" + addition;
        existing.setContent(merged);
        existing.setUpdatedAt(Instant.now());
        return noteRepository.update(existing);
    }

    public void deleteNote(AuthSession actor, Long noteId) {
        requireWriter(actor);
        LectureNote existing = ownedNote(actor, noteId, "Anda tidak memiliki izin menghapus catatan ini.");
        if (!noteRepository.deleteByIdAndUserId(noteId, actor.userId())) {
            throw new DomainException("Gagal menghapus catatan.");
        }
        if (existing.getSourceType().isFile()) {
            fileStorage.deleteFile(existing.getSourcePathOrUrl());
        }
    }

    public String fetchYoutubeTranscript(AuthSession actor, String youtubeUrl) {
        requireWriter(actor);
        String videoId = YoutubeLinks.extractVideoId(youtubeUrl)
                .orElseThrow(() -> new DomainException("URL YouTube tidak valid. Contoh: https://www.youtube.com/watch?v=..."));
        String transcript = transcriptPort.fetchTranscript(videoId);
        if (transcript == null || transcript.isBlank()) {
            throw new DomainException("Transkrip video kosong. Tempel transkrip secara manual.");
        }
        return limit(transcript.trim());
    }

    // ------------------------------------------------------------- internal

    private record CleanFields(String title, String courseName, String sessionLabel, String content) {
    }

    private record SourceData(SourceType type, String pathOrUrl, String extracted, String newFilePath) {
    }

    private CleanFields validate(NoteInput input) {
        String title = requireText(input.title(), "Judul catatan wajib diisi.");
        String course = requireText(input.courseName(), "Mata kuliah/topik wajib diisi.");
        String session = input.sessionLabel() == null ? "" : input.sessionLabel().trim();
        String content = input.content() == null ? "" : input.content().trim();
        SourceType type = input.sourceType() != null ? input.sourceType() : SourceType.NONE;

        if (title.length() > MAX_TITLE) {
            throw new DomainException("Judul maksimal " + MAX_TITLE + " karakter.");
        }
        if (course.length() > MAX_COURSE) {
            throw new DomainException("Nama mata kuliah maksimal " + MAX_COURSE + " karakter.");
        }
        if (session.length() > MAX_SESSION) {
            throw new DomainException("Label sesi maksimal " + MAX_SESSION + " karakter.");
        }
        if (type == SourceType.NONE && content.isEmpty()) {
            throw new DomainException("Isi catatan wajib diisi, atau lampirkan PDF, gambar, atau URL YouTube.");
        }
        if (input.studyStatus() == null) {
            throw new DomainException("Status belajar wajib dipilih.");
        }
        return new CleanFields(title, course, session.isEmpty() ? null : session, content);
    }

    private SourceData resolveSource(NoteInput input, LectureNote existing) {
        SourceType type = input.sourceType() != null ? input.sourceType() : SourceType.NONE;
        boolean hasFile = input.fileBytes() != null && input.fileBytes().length > 0;

        if (type == SourceType.NONE) {
            return new SourceData(SourceType.NONE, null, null, null);
        }
        if (type == SourceType.YOUTUBE) {
            return resolveYoutubeSource(input);
        }
        // PDF atau IMAGE
        if (hasFile) {
            return resolveUploadedSource(input, type);
        }
        if (existing != null && existing.getSourceType() == type) {
            return keepExistingSource(input, existing, type);
        }
        throw new DomainException(type == SourceType.PDF
                ? "Unggah file PDF terlebih dahulu."
                : "Unggah file gambar JPG/PNG terlebih dahulu.");
    }

    private SourceData resolveYoutubeSource(NoteInput input) {
        String videoId = YoutubeLinks.extractVideoId(input.youtubeUrl())
                .orElseThrow(() -> new DomainException(
                        "URL YouTube tidak valid. Contoh: https://www.youtube.com/watch?v=..."));
        return new SourceData(SourceType.YOUTUBE, YoutubeLinks.canonicalWatchUrl(videoId),
                cleanLongText(input.extractedText()), null);
    }

    private SourceData resolveUploadedSource(NoteInput input, SourceType type) {
        String saved = fileStorage.saveFile("notes", input.fileName(), input.fileContentType(), input.fileBytes());
        if (!matchesType(type, saved)) {
            fileStorage.deleteFile(saved);
            throw new DomainException(type == SourceType.PDF
                    ? "File yang dipilih bukan dokumen PDF."
                    : "File yang dipilih bukan gambar JPG/PNG.");
        }
        return new SourceData(type, saved, extractPdfText(input, type, saved), saved);
    }

    private String extractPdfText(NoteInput input, SourceType type, String savedPath) {
        if (type != SourceType.PDF) {
            return null;
        }
        try {
            return cleanLongText(pdfTextExtractor.extractText(input.fileBytes()));
        } catch (RuntimeException e) {
            fileStorage.deleteFile(savedPath);
            throw e;
        }
    }

    private SourceData keepExistingSource(NoteInput input, LectureNote existing, SourceType type) {
        String extracted = null;
        if (type == SourceType.PDF) {
            extracted = input.extractedText() != null
                    ? cleanLongText(input.extractedText())
                    : existing.getExtractedContent();
        }
        return new SourceData(type, existing.getSourcePathOrUrl(), extracted, null);
    }

    boolean matchesType(SourceType type, String path) {
        if (path == null) {
            return false;
        }
        String lower = path.toLowerCase(Locale.ROOT);
        return switch (type) {
            case PDF -> lower.endsWith(".pdf");
            case IMAGE -> lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg");
            default -> false;
        };
    }

    private String cleanLongText(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        return limit(text.trim());
    }

    private String limit(String text) {
        if (text.length() > MAX_EXTRACTED_CHARS) {
            throw new DomainException("Teks hasil ekstraksi/transkrip terlalu panjang (maksimal "
                    + MAX_EXTRACTED_CHARS + " karakter).");
        }
        return text;
    }

    private LectureNote ownedNote(AuthSession actor, Long noteId, String forbiddenMessage) {
        if (noteId == null) {
            throw new DomainException("ID catatan tidak valid.");
        }
        LectureNote note = noteRepository.findById(noteId)
                .orElseThrow(() -> new DomainException("Catatan tidak ditemukan."));
        if (!note.getUserId().equals(actor.userId())) {
            throw new DomainException(forbiddenMessage);
        }
        return note;
    }

    private void requireActor(AuthSession actor) {
        if (actor == null || actor.userId() == null) {
            throw new DomainException("Silakan login terlebih dahulu.");
        }
    }

    private void requireWriter(AuthSession actor) {
        requireActor(actor);
        if (actor.isAdmin()) {
            throw new DomainException("Akun admin hanya dapat melihat data (read-only).");
        }
    }

    private String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new DomainException(message);
        }
        return value.trim();
    }

    private boolean matches(LectureNote note, String searchQuery, String courseFilter, StudyStatus statusFilter) {
        if (statusFilter != null && note.getStudyStatus() != statusFilter) {
            return false;
        }
        if (courseFilter != null && !courseFilter.isBlank()
                && !courseFilter.trim().equalsIgnoreCase(note.getCourseName().trim())) {
            return false;
        }
        if (searchQuery == null || searchQuery.isBlank()) {
            return true;
        }
        return containsIgnoreCase(note.getTitle(), searchQuery)
                || containsIgnoreCase(note.getCourseName(), searchQuery)
                || containsIgnoreCase(note.getSessionLabel(), searchQuery)
                || containsIgnoreCase(note.getContent(), searchQuery)
                || containsIgnoreCase(note.getExtractedContent(), searchQuery);
    }

    private boolean containsIgnoreCase(String haystack, String needle) {
        if (haystack == null) {
            return false;
        }
        return haystack.toLowerCase(Locale.ROOT).contains(needle.trim().toLowerCase(Locale.ROOT));
    }
}
