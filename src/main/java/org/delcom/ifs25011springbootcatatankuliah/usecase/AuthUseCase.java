package org.delcom.ifs25011springbootcatatankuliah.usecase;

import org.delcom.ifs25011springbootcatatankuliah.domain.exception.DomainException;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.Role;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.User;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.PasswordHasher;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.UserRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class AuthUseCase {

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;

    public AuthUseCase(UserRepository userRepository, PasswordHasher passwordHasher) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
    }

    public User register(String username, String email, String fullName, String rawPassword) {
        String cleanUsername = normalizeRequired(username, "Username wajib diisi.").toLowerCase();
        String cleanEmail = normalizeRequired(email, "Email wajib diisi.").toLowerCase();
        String cleanFullName = normalizeRequired(fullName, "Nama lengkap wajib diisi.");
        if (rawPassword == null || rawPassword.length() < 6) {
            throw new DomainException("Password minimal 6 karakter.");
        }
        if (!cleanEmail.contains("@")) {
            throw new DomainException("Format email tidak valid.");
        }
        if (userRepository.existsByUsername(cleanUsername)) {
            throw new DomainException("Username sudah digunakan.");
        }
        if (userRepository.existsByEmail(cleanEmail)) {
            throw new DomainException("Email sudah terdaftar.");
        }

        Instant now = Instant.now();
        User user = new User(
                null,
                UUID.randomUUID().toString(),
                cleanUsername,
                cleanEmail,
                cleanFullName,
                passwordHasher.hash(rawPassword),
                Role.USER,
                null,
                now,
                now
        );
        return userRepository.save(user);
    }

    public AuthSession login(String usernameOrEmail, String rawPassword) {
        String identifier = normalizeRequired(usernameOrEmail, "Username atau email wajib diisi.").toLowerCase();
        if (rawPassword == null || rawPassword.isBlank()) {
            throw new DomainException("Password wajib diisi.");
        }

        User user = userRepository.findByUsernameOrEmail(identifier)
                .orElseThrow(() -> new DomainException("Username/email atau password salah."));

        if (!passwordHasher.verify(rawPassword, user.getPasswordHash())) {
            throw new DomainException("Username/email atau password salah.");
        }

        return AuthSession.fromUser(user);
    }

    public void ensureInitialAdmin(String username, String rawPassword) {
        if (username == null || username.isBlank() || rawPassword == null || rawPassword.isBlank()) {
            return;
        }
        String cleanUsername = username.trim().toLowerCase();
        if (userRepository.existsByUsername(cleanUsername)) {
            return;
        }
        Instant now = Instant.now();
        User admin = new User(
                null,
                UUID.randomUUID().toString(),
                cleanUsername,
                cleanUsername + "@catatankuliah.local",
                "Administrator",
                passwordHasher.hash(rawPassword),
                Role.ADMIN,
                null,
                now,
                now
        );
        userRepository.save(admin);
    }

    public List<User> listAllUsers(AuthSession actor) {
        if (actor == null || !actor.isAdmin()) {
            throw new DomainException("Hanya admin yang dapat melihat daftar pengguna.");
        }
        return userRepository.findAllOrderByCreatedAtDesc();
    }

    private String normalizeRequired(String value, String errorMessage) {
        if (value == null || value.isBlank()) {
            throw new DomainException(errorMessage);
        }
        return value.trim();
    }
}
