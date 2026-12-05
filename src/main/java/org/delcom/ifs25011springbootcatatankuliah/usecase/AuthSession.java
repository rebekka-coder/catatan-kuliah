package org.delcom.ifs25011springbootcatatankuliah.usecase;

import org.delcom.ifs25011springbootcatatankuliah.domain.model.Role;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.User;

public record AuthSession(
        Long userId,
        String uid,
        String username,
        String email,
        String fullName,
        Role role,
        String avatarPath
) {
    public static AuthSession fromUser(User user) {
        return new AuthSession(
                user.getId(),
                user.getUid(),
                user.getUsername(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                user.getAvatarPath()
        );
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }
}
