package org.delcom.ifs25011springbootcatatankuliah.adapter.persistence.jdbc;

import org.delcom.ifs25011springbootcatatankuliah.domain.model.AdminNoteView;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.LectureNote;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.NoteStatus;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.LectureNoteRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;

import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public class JdbcLectureNoteRepository implements LectureNoteRepository {

    private final JdbcTemplate jdbcTemplate;

    private static final RowMapper<LectureNote> NOTE_ROW_MAPPER = (rs, rowNum) -> {
        Timestamp createdTs = rs.getTimestamp("created_at");
        Timestamp updatedTs = rs.getTimestamp("updated_at");
        return new LectureNote(
                rs.getLong("id"),
                rs.getLong("user_id"),
                rs.getString("title"),
                rs.getString("course_name"),
                rs.getInt("meeting_number"),
                rs.getString("lecture_date"),
                rs.getString("content"),
                rs.getString("attachment_path"),
                NoteStatus.fromString(rs.getString("status")),
                rs.getString("ai_summary"),
                createdTs != null ? createdTs.toInstant() : Instant.now(),
                updatedTs != null ? updatedTs.toInstant() : Instant.now()
        );
    };

    public JdbcLectureNoteRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Optional<LectureNote> findById(Long id) {
        List<LectureNote> list = jdbcTemplate.query(
                "SELECT * FROM lecture_notes WHERE id = ?",
                NOTE_ROW_MAPPER,
                id
        );
        return list.stream().findFirst();
    }

    @Override
    public List<LectureNote> findByUserIdOrderByCreatedAtDesc(Long userId) {
        return jdbcTemplate.query(
                "SELECT * FROM lecture_notes WHERE user_id = ? ORDER BY created_at DESC, id DESC",
                NOTE_ROW_MAPPER,
                userId
        );
    }

    @Override
    public List<AdminNoteView> findAllWithAuthorOrderByCreatedAtDesc() {
        String sql = "SELECT n.*, u.full_name AS author_name, u.username AS author_username, u.email AS author_email " +
                "FROM lecture_notes n " +
                "JOIN users u ON u.id = n.user_id " +
                "ORDER BY n.created_at DESC, n.id DESC";
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            LectureNote note = NOTE_ROW_MAPPER.mapRow(rs, rowNum);
            return new AdminNoteView(
                    note,
                    rs.getString("author_name"),
                    rs.getString("author_username"),
                    rs.getString("author_email")
            );
        });
    }

    @Override
    public LectureNote save(LectureNote note) {
        Instant now = Instant.now();
        Instant createdAt = note.getCreatedAt() != null ? note.getCreatedAt() : now;
        Instant updatedAt = note.getUpdatedAt() != null ? note.getUpdatedAt() : now;

        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO lecture_notes (user_id, title, course_name, meeting_number, lecture_date, content, attachment_path, status, ai_summary, created_at, updated_at) " +
                            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    new String[]{"id"}
            );
            ps.setLong(1, note.getUserId());
            ps.setString(2, note.getTitle());
            ps.setString(3, note.getCourseName());
            ps.setInt(4, note.getMeetingNumber());
            ps.setString(5, note.getLectureDate());
            ps.setString(6, note.getContent());
            ps.setString(7, note.getAttachmentPath());
            ps.setString(8, note.getStatus().name());
            ps.setString(9, note.getAiSummary());
            ps.setTimestamp(10, Timestamp.from(createdAt));
            ps.setTimestamp(11, Timestamp.from(updatedAt));
            return ps;
        }, keyHolder);

        if (keyHolder.getKey() != null) {
            note.setId(keyHolder.getKey().longValue());
        }
        note.setCreatedAt(createdAt);
        note.setUpdatedAt(updatedAt);
        return note;
    }

    @Override
    public LectureNote update(LectureNote note) {
        Instant updatedAt = note.getUpdatedAt() != null ? note.getUpdatedAt() : Instant.now();
        jdbcTemplate.update(
                "UPDATE lecture_notes SET title = ?, course_name = ?, meeting_number = ?, lecture_date = ?, content = ?, attachment_path = ?, status = ?, ai_summary = ?, updated_at = ? " +
                        "WHERE id = ? AND user_id = ?",
                note.getTitle(),
                note.getCourseName(),
                note.getMeetingNumber(),
                note.getLectureDate(),
                note.getContent(),
                note.getAttachmentPath(),
                note.getStatus().name(),
                note.getAiSummary(),
                Timestamp.from(updatedAt),
                note.getId(),
                note.getUserId()
        );
        note.setUpdatedAt(updatedAt);
        return note;
    }

    @Override
    public boolean deleteByIdAndUserId(Long id, Long userId) {
        int affected = jdbcTemplate.update(
                "DELETE FROM lecture_notes WHERE id = ? AND user_id = ?",
                id,
                userId
        );
        return affected > 0;
    }
}
