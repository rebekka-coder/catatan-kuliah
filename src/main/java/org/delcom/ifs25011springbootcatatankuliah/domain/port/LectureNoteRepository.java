package org.delcom.ifs25011springbootcatatankuliah.domain.port;

import org.delcom.ifs25011springbootcatatankuliah.domain.model.AdminNoteView;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.LectureNote;

import java.util.List;
import java.util.Optional;

public interface LectureNoteRepository {

    Optional<LectureNote> findById(Long id);

    List<LectureNote> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<AdminNoteView> findAllWithAuthorOrderByCreatedAtDesc();

    LectureNote save(LectureNote note);

    LectureNote update(LectureNote note);

    boolean deleteByIdAndUserId(Long id, Long userId);
}
