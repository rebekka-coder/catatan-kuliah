package org.delcom.ifs25011springbootcatatankuliah.usecase;

import org.delcom.ifs25011springbootcatatankuliah.domain.exception.DomainException;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.User;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.FileStorage;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.PasswordHasher;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.UserRepository;

import java.time.Instant;

public class ProfileUseCase {

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;
    private final FileStorage fileStorage;

    public ProfileUseCase(
            UserRepository userRepository,
            PasswordHasher passwordHasher,
            FileStorage fileStorage
    ) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
        this.fileStorage = fileStorage;
    }

    public User getProfile(Long userId) {
        if (userId == null) {
            throw new DomainException("Sesi pengguna tidak valid.");
        }
        return userRepository.findById(userId)
                .orElseThrow(() -> new DomainException("Pengguna tidak ditemukan."));
    }

    public User updateProfile(
            AuthSession actor,
            String fullName,
            String username,
            String email,
            byte[] avatarBytes,
            String avatarFilename,
            String avatarContentType
    ) {
        if (actor == null) {
            throw new DomainException("Silakan login terlebih dahulu.");
        }
        User user = getProfile(actor.userId());

        String cleanFullName = fullName != null ? fullName.trim() : "";
        String cleanUsername = normalizeIdentifier(username);
        String cleanEmail = normalizeIdentifier(email);

        validateRequiredFields(cleanFullName, cleanUsername, cleanEmail);
        ensureIdentityAvailable(user, cleanUsername, cleanEmail);

        user.setFullName(cleanFullName);
        user.setUsername(cleanUsername);
        user.setEmail(cleanEmail);

        replaceAvatar(user, avatarBytes, avatarFilename, avatarContentType);

        user.setUpdatedAt(Instant.now());
        return userRepository.update(user);
    }

    private static String normalizeIdentifier(String value) {
        return value != null ? value.trim().toLowerCase() : "";
    }

    private static void validateRequiredFields(String fullName, String username, String email) {
        if (fullName.isEmpty()) {
            throw new DomainException("Nama lengkap wajib diisi.");
        }
        if (username.isEmpty()) {
            throw new DomainException("Username wajib diisi.");
        }
        if (email.isEmpty() || !email.contains("@")) {
            throw new DomainException("Format email tidak valid.");
        }
    }

    private void ensureIdentityAvailable(User user, String username, String email) {
        if (!username.equalsIgnoreCase(user.getUsername()) && userRepository.existsByUsername(username)) {
            throw new DomainException("Username sudah digunakan pengguna lain.");
        }
        if (!email.equalsIgnoreCase(user.getEmail()) && userRepository.existsByEmail(email)) {
            throw new DomainException("Email sudah digunakan pengguna lain.");
        }
    }

    private void replaceAvatar(User user, byte[] avatarBytes, String avatarFilename, String avatarContentType) {
        if (avatarBytes == null || avatarBytes.length == 0) {
            return;
        }
        String newAvatarPath = fileStorage.saveFile("avatars", avatarFilename, avatarContentType, avatarBytes);
        String oldAvatarPath = user.getAvatarPath();
        user.setAvatarPath(newAvatarPath);
        if (oldAvatarPath != null && !oldAvatarPath.isBlank()) {
            fileStorage.deleteFile(oldAvatarPath);
        }
    }

    public void changePassword(AuthSession actor, String currentPassword, String newPassword) {
        if (actor == null) {
            throw new DomainException("Silakan login terlebih dahulu.");
        }
        if (newPassword == null || newPassword.length() < 6) {
            throw new DomainException("Password baru minimal 6 karakter.");
        }
        User user = getProfile(actor.userId());
        if (!passwordHasher.verify(currentPassword, user.getPasswordHash())) {
            throw new DomainException("Password saat ini salah.");
        }
        user.setPasswordHash(passwordHasher.hash(newPassword));
        user.setUpdatedAt(Instant.now());
        userRepository.update(user);
    }
}
