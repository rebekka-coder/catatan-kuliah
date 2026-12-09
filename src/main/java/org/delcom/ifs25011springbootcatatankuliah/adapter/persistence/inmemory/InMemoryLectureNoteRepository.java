package org.delcom.ifs25011springbootcatatankuliah.adapter.persistence.inmemory;

import org.delcom.ifs25011springbootcatatankuliah.domain.model.AdminNoteView;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.LectureNote;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.User;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.LectureNoteRepository;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.UserRepository;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class InMemoryLectureNoteRepository implements LectureNoteRepository {

    private final Map<Long, LectureNote> store = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong(1);
    private final UserRepository userRepository;

    public InMemoryLectureNoteRepository(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public Optional<LectureNote> findById(Long id) {
        return Optional.ofNullable(store.get(id)).map(this::copy);
    }

    @Override
    public List<LectureNote> findByUserIdOrderByCreatedAtDesc(Long userId) {
        return store.values().stream()
                .filter(n -> n.getUserId().equals(userId))
                .sorted(Comparator.comparing(LectureNote::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(LectureNote::getId, Comparator.reverseOrder()))
                .map(this::copy)
                .toList();
    }

    @Override
    public List<AdminNoteView> findAllWithAuthorOrderByCreatedAtDesc() {
        return store.values().stream()
                .sorted(Comparator.comparing(LectureNote::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(LectureNote::getId, Comparator.reverseOrder()))
                .map(note -> {
                    User author = userRepository.findById(note.getUserId()).orElse(null);
                    return new AdminNoteView(
                            copy(note),
                            author != null ? author.getFullName() : "Tidak diketahui",
                            author != null ? author.getUsername() : "-",
                            author != null ? author.getEmail() : "-"
                    );
                })
                .toList();
    }

    @Override
    public LectureNote save(LectureNote note) {
        long id = sequence.getAndIncrement();
        Instant now = Instant.now();
        LectureNote saved = copy(note);
        saved.setId(id);
        if (saved.getCreatedAt() == null) saved.setCreatedAt(now);
        if (saved.getUpdatedAt() == null) saved.setUpdatedAt(now);
        store.put(id, saved);
        return copy(saved);
    }

    @Override
    public LectureNote update(LectureNote note) {
        if (note.getId() == null || !store.containsKey(note.getId())) {
            throw new IllegalArgumentException("Catatan tidak ditemukan untuk update: " + note.getId());
        }
        LectureNote updated = copy(note);
        if (updated.getUpdatedAt() == null) {
            updated.setUpdatedAt(Instant.now());
        }
        store.put(updated.getId(), updated);
        return copy(updated);
    }

    @Override
    public boolean deleteByIdAndUserId(Long id, Long userId) {
        LectureNote existing = store.get(id);
        if (existing == null || !existing.getUserId().equals(userId)) {
            return false;
        }
        store.remove(id);
        return true;
    }

    private LectureNote copy(LectureNote src) {
        return new LectureNote(
                src.getId(),
                src.getUserId(),
                src.getTitle(),
                src.getCourseName(),
                src.getSessionLabel(),
                src.getStudyStatus(),
                src.getContent(),
                src.getSourceType(),
                src.getSourcePathOrUrl(),
                src.getExtractedContent(),
                src.getCreatedAt(),
                src.getUpdatedAt()
        );
    }
}
