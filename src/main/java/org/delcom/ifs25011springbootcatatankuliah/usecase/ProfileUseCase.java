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
        String cleanUsername = username != null ? username.trim().toLowerCase() : "";
        String cleanEmail = email != null ? email.trim().toLowerCase() : "";

        if (cleanFullName.isEmpty()) {
            throw new DomainException("Nama lengkap wajib diisi.");
        }
        if (cleanUsername.isEmpty()) {
            throw new DomainException("Username wajib diisi.");
        }
        if (cleanEmail.isEmpty() || !cleanEmail.contains("@")) {
            throw new DomainException("Format email tidak valid.");
        }

        if (!cleanUsername.equalsIgnoreCase(user.getUsername()) && userRepository.existsByUsername(cleanUsername)) {
            throw new DomainException("Username sudah digunakan pengguna lain.");
        }
        if (!cleanEmail.equalsIgnoreCase(user.getEmail()) && userRepository.existsByEmail(cleanEmail)) {
            throw new DomainException("Email sudah digunakan pengguna lain.");
        }

        user.setFullName(cleanFullName);
        user.setUsername(cleanUsername);
        user.setEmail(cleanEmail);

        if (avatarBytes != null && avatarBytes.length > 0) {
            replaceAvatar(user, avatarFilename, avatarContentType, avatarBytes);
        }

        user.setUpdatedAt(Instant.now());
        return userRepository.update(user);
    }

    private void replaceAvatar(User user, String filename, String contentType, byte[] bytes) {
        String newAvatarPath = fileStorage.saveFile("avatars", filename, contentType, bytes);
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
