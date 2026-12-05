package org.delcom.ifs25011springbootcatatankuliah.adapter.persistence.jdbc;

import org.delcom.ifs25011springbootcatatankuliah.domain.model.Role;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.User;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.UserRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public class JdbcUserRepository implements UserRepository {

    private final JdbcTemplate jdbcTemplate;

    private static final RowMapper<User> USER_ROW_MAPPER = (rs, rowNum) -> {
        Timestamp createdTs = rs.getTimestamp("created_at");
        Timestamp updatedTs = rs.getTimestamp("updated_at");
        return new User(
                rs.getLong("id"),
                rs.getString("uid"),
                rs.getString("username"),
                rs.getString("email"),
                rs.getString("full_name"),
                rs.getString("password_hash"),
                Role.fromString(rs.getString("role")),
                rs.getString("avatar_path"),
                createdTs != null ? createdTs.toInstant() : Instant.now(),
                updatedTs != null ? updatedTs.toInstant() : Instant.now()
        );
    };

    public JdbcUserRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Optional<User> findById(Long id) {
        List<User> list = jdbcTemplate.query("SELECT * FROM users WHERE id = ?", USER_ROW_MAPPER, id);
        return list.stream().findFirst();
    }

    @Override
    public Optional<User> findByUsername(String username) {
        List<User> list = jdbcTemplate.query(
                "SELECT * FROM users WHERE LOWER(username) = LOWER(?)",
                USER_ROW_MAPPER,
                username
        );
        return list.stream().findFirst();
    }

    @Override
    public Optional<User> findByEmail(String email) {
        List<User> list = jdbcTemplate.query(
                "SELECT * FROM users WHERE LOWER(email) = LOWER(?)",
                USER_ROW_MAPPER,
                email
        );
        return list.stream().findFirst();
    }

    @Override
    public Optional<User> findByUsernameOrEmail(String identifier) {
        List<User> list = jdbcTemplate.query(
                "SELECT * FROM users WHERE LOWER(username) = LOWER(?) OR LOWER(email) = LOWER(?)",
                USER_ROW_MAPPER,
                identifier,
                identifier
        );
        return list.stream().findFirst();
    }

    @Override
    public List<User> findAllOrderByCreatedAtDesc() {
        return jdbcTemplate.query("SELECT * FROM users ORDER BY created_at DESC, id DESC", USER_ROW_MAPPER);
    }

    @Override
    public User save(User user) {
        Instant now = Instant.now();
        Instant createdAt = user.getCreatedAt() != null ? user.getCreatedAt() : now;
        Instant updatedAt = user.getUpdatedAt() != null ? user.getUpdatedAt() : now;

        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO users (uid, username, email, full_name, password_hash, role, avatar_path, created_at, updated_at) " +
                            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    new String[]{"id"}
            );
            ps.setString(1, user.getUid());
            ps.setString(2, user.getUsername());
            ps.setString(3, user.getEmail());
            ps.setString(4, user.getFullName());
            ps.setString(5, user.getPasswordHash());
            ps.setString(6, user.getRole().name());
            ps.setString(7, user.getAvatarPath());
            ps.setTimestamp(8, Timestamp.from(createdAt));
            ps.setTimestamp(9, Timestamp.from(updatedAt));
            return ps;
        }, keyHolder);

        if (keyHolder.getKey() != null) {
            user.setId(keyHolder.getKey().longValue());
        }
        user.setCreatedAt(createdAt);
        user.setUpdatedAt(updatedAt);
        return user;
    }

    @Override
    public User update(User user) {
        Instant updatedAt = user.getUpdatedAt() != null ? user.getUpdatedAt() : Instant.now();
        jdbcTemplate.update(
                "UPDATE users SET username = ?, email = ?, full_name = ?, password_hash = ?, role = ?, avatar_path = ?, updated_at = ? WHERE id = ?",
                user.getUsername(),
                user.getEmail(),
                user.getFullName(),
                user.getPasswordHash(),
                user.getRole().name(),
                user.getAvatarPath(),
                Timestamp.from(updatedAt),
                user.getId()
        );
        user.setUpdatedAt(updatedAt);
        return user;
    }

    @Override
    public boolean existsByUsername(String username) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE LOWER(username) = LOWER(?)",
                Integer.class,
                username
        );
        return count != null && count > 0;
    }

    @Override
    public boolean existsByEmail(String email) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE LOWER(email) = LOWER(?)",
                Integer.class,
                email
        );
        return count != null && count > 0;
    }

    @Override
    public long count() {
        Long count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM users", Long.class);
        return count != null ? count : 0L;
    }
}
