package org.delcom.ifs25011springbootcatatankuliah.adapter.persistence.inmemory;

import org.delcom.ifs25011springbootcatatankuliah.domain.model.User;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.UserRepository;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class InMemoryUserRepository implements UserRepository {

    private final Map<Long, User> store = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong(1);

    @Override
    public Optional<User> findById(Long id) {
        return Optional.ofNullable(store.get(id)).map(this::copy);
    }

    @Override
    public Optional<User> findByUsername(String username) {
        if (username == null) return Optional.empty();
        return store.values().stream()
                .filter(u -> username.equalsIgnoreCase(u.getUsername()))
                .findFirst()
                .map(this::copy);
    }

    @Override
    public Optional<User> findByEmail(String email) {
        if (email == null) return Optional.empty();
        return store.values().stream()
                .filter(u -> email.equalsIgnoreCase(u.getEmail()))
                .findFirst()
                .map(this::copy);
    }

    @Override
    public Optional<User> findByUsernameOrEmail(String identifier) {
        if (identifier == null) return Optional.empty();
        return store.values().stream()
                .filter(u -> identifier.equalsIgnoreCase(u.getUsername()) || identifier.equalsIgnoreCase(u.getEmail()))
                .findFirst()
                .map(this::copy);
    }

    @Override
    public List<User> findAllOrderByCreatedAtDesc() {
        return store.values().stream()
                .sorted(Comparator.comparing(User::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(User::getId, Comparator.reverseOrder()))
                .map(this::copy)
                .toList();
    }

    @Override
    public User save(User user) {
        long id = sequence.getAndIncrement();
        Instant now = Instant.now();
        User saved = copy(user);
        saved.setId(id);
        if (saved.getCreatedAt() == null) saved.setCreatedAt(now);
        if (saved.getUpdatedAt() == null) saved.setUpdatedAt(now);
        store.put(id, saved);
        return copy(saved);
    }

    @Override
    public User update(User user) {
        if (user.getId() == null || !store.containsKey(user.getId())) {
            throw new IllegalArgumentException("User tidak ditemukan untuk update: " + user.getId());
        }
        User updated = copy(user);
        if (updated.getUpdatedAt() == null) {
            updated.setUpdatedAt(Instant.now());
        }
        store.put(updated.getId(), updated);
        return copy(updated);
    }

    @Override
    public boolean existsByUsername(String username) {
        return findByUsername(username).isPresent();
    }

    @Override
    public boolean existsByEmail(String email) {
        return findByEmail(email).isPresent();
    }

    @Override
    public long count() {
        return store.size();
    }

    private User copy(User src) {
        return new User(
                src.getId(),
                src.getUid(),
                src.getUsername(),
                src.getEmail(),
                src.getFullName(),
                src.getPasswordHash(),
                src.getRole(),
                src.getAvatarPath(),
                src.getCreatedAt(),
                src.getUpdatedAt()
        );
    }
}
