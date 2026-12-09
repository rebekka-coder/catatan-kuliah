package org.delcom.ifs25011springbootcatatankuliah.usecase;

import org.delcom.ifs25011springbootcatatankuliah.adapter.persistence.inmemory.InMemoryUserRepository;
import org.delcom.ifs25011springbootcatatankuliah.adapter.security.Pbkdf2PasswordHasher;
import org.delcom.ifs25011springbootcatatankuliah.domain.exception.DomainException;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.Role;
import org.delcom.ifs25011springbootcatatankuliah.domain.model.User;
import org.delcom.ifs25011springbootcatatankuliah.domain.port.FileStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class AuthProfileCoverageTest {

    private InMemoryUserRepository users;
    private AuthUseCase auth;
    private ProfileUseCase profiles;
    private RecordingStorage storage;

    @BeforeEach
    void setUp() {
        users = new InMemoryUserRepository();
        Pbkdf2PasswordHasher hasher = new Pbkdf2PasswordHasher();
        storage = new RecordingStorage();
        auth = new AuthUseCase(users, hasher);
        profiles = new ProfileUseCase(users, hasher, storage);
    }

    @Test
    void authRejectsInvalidRegistrationAndLoginInputs() {
        assertThrows(DomainException.class, () -> auth.register(null, "a@b", "A", "secret"));
        assertThrows(DomainException.class, () -> auth.register("u", null, "A", "secret"));
        assertThrows(DomainException.class, () -> auth.register("u", "a@b", " ", "secret"));
        assertThrows(DomainException.class, () -> auth.register("u", "a@b", "A", null));
        assertThrows(DomainException.class, () -> auth.register("u", "a@b", "A", "12345"));
        assertThrows(DomainException.class, () -> auth.register("u", "bad-email", "A", "secret"));

        auth.register("first", "first@example.test", "First User", "secret1");
        assertThrows(DomainException.class,
                () -> auth.register("FIRST", "other@example.test", "Other", "secret1"));
        assertThrows(DomainException.class,
                () -> auth.register("other", "FIRST@example.test", "Other", "secret1"));

        assertThrows(DomainException.class, () -> auth.login(null, "secret1"));
        assertThrows(DomainException.class, () -> auth.login("first", null));
        assertThrows(DomainException.class, () -> auth.login("first", " "));
        assertThrows(DomainException.class, () -> auth.login("unknown", "secret1"));
        assertThrows(DomainException.class, () -> auth.login("first", "wrong"));
        assertEquals("first", auth.login("FIRST", "secret1").username());
        assertEquals("first", auth.login("first@example.test", "secret1").username());
    }

    @Test
    void initialAdminAndAdminListingAreGuardedAndIdempotent() {
        auth.ensureInitialAdmin(null, "secret");
        auth.ensureInitialAdmin(" ", "secret");
        auth.ensureInitialAdmin("admin", null);
        auth.ensureInitialAdmin("admin", " ");
        assertEquals(0, users.count());
        auth.ensureInitialAdmin("admin", "secret1");
        auth.ensureInitialAdmin("ADMIN", "other-secret");
        assertEquals(1, users.count());
        AuthSession admin = auth.login("admin", "secret1");
        assertTrue(admin.isAdmin());
        assertEquals(1, auth.listAllUsers(admin).size());
        assertThrows(DomainException.class, () -> auth.listAllUsers(null));
        assertThrows(DomainException.class, () -> auth.listAllUsers(
                new AuthSession(1L, "u", "u", "u@e.test", "User", Role.USER, null)));
    }

    @Test
    void profileValidatesAndUpdatesIdentityAndAvatar() {
        User user = users.save(user("member", "member@example.test", "Member", null));
        User other = users.save(user("other", "other@example.test", "Other", null));
        AuthSession actor = AuthSession.fromUser(user);
        assertThrows(DomainException.class, () -> profiles.getProfile(null));
        assertThrows(DomainException.class, () -> profiles.getProfile(999L));
        assertEquals(user.getId(), profiles.getProfile(user.getId()).getId());
        assertThrows(DomainException.class,
                () -> profiles.updateProfile(null, "Name", "member", "member@example.test", null, null, null));
        assertThrows(DomainException.class,
                () -> profiles.updateProfile(new AuthSession(null, null, null, null, null, Role.USER, null),
                        "Name", "member", "member@example.test", null, null, null));

        assertThrows(DomainException.class,
                () -> profiles.updateProfile(actor, " ", "member", "member@example.test", null, null, null));
        assertThrows(DomainException.class,
                () -> profiles.updateProfile(actor, null, "member", "member@example.test", null, null, null));
        assertThrows(DomainException.class,
                () -> profiles.updateProfile(actor, "Name", " ", "member@example.test", null, null, null));
        assertThrows(DomainException.class,
                () -> profiles.updateProfile(actor, "Name", null, "member@example.test", null, null, null));
        assertThrows(DomainException.class,
                () -> profiles.updateProfile(actor, "Name", "member", "bad-email", null, null, null));
        assertThrows(DomainException.class,
                () -> profiles.updateProfile(actor, "Name", "member", null, null, null, null));
        assertThrows(DomainException.class,
                () -> profiles.updateProfile(actor, "Name", "other", "member@example.test", null, null, null));
        assertThrows(DomainException.class,
                () -> profiles.updateProfile(actor, "Name", "member", "other@example.test", null, null, null));

        User updated = profiles.updateProfile(actor, " Member Renamed ", "MEMBER", "MEMBER@example.test",
                new byte[]{1}, "avatar.png", "image/png");
        assertEquals("Member Renamed", updated.getFullName());
        assertEquals("/uploads/avatars/new.png", updated.getAvatarPath());
        assertTrue(storage.saved);
        assertFalse(storage.deleted);

        updated.setAvatarPath(" /old/avatar.png ");
        users.update(updated);
        profiles.updateProfile(AuthSession.fromUser(updated), "Renamed", "member", "member@example.test",
                new byte[]{2}, "avatar2.png", "image/png");
        assertTrue(storage.deleted);

        updated.setAvatarPath(" ");
        users.update(updated);
        profiles.updateProfile(AuthSession.fromUser(updated), "Renamed", "member", "member@example.test",
                new byte[]{3}, "avatar3.png", "image/png");
        assertTrue(storage.deleted);
        profiles.updateProfile(actor, "Updated", "member", "member@example.test",
                new byte[0], null, null);
        profiles.updateProfile(actor, "Updated", "member", "member@example.test", null, null, null);
        User renamed = profiles.updateProfile(actor, "New Identity", "new-member",
                "new-member@example.test", null, null, null);
        assertEquals("new-member", renamed.getUsername());
    }

    @Test
    void profilePasswordChangeChecksCurrentAndNewCredentials() {
        User user = users.save(user("password-user", "password@example.test", "Password User", null));
        AuthSession actor = AuthSession.fromUser(user);
        assertThrows(DomainException.class, () -> profiles.changePassword(null, "old", "newpass"));
        assertThrows(DomainException.class, () -> profiles.changePassword(actor, "old", null));
        assertThrows(DomainException.class, () -> profiles.changePassword(actor, "old", "12345"));
        assertThrows(DomainException.class, () -> profiles.changePassword(actor, "wrong", "newpass"));
        profiles.changePassword(actor, "secret1", "newpass");
        assertTrue(auth.login("password-user", "newpass").userId().equals(user.getId()));
    }

    private User user(String username, String email, String name, String avatar) {
        Pbkdf2PasswordHasher hasher = new Pbkdf2PasswordHasher();
        Instant now = Instant.now();
        return new User(null, username + "-uid", username, email, name,
                hasher.hash("secret1"), Role.USER, avatar, now, now);
    }

    private static class RecordingStorage implements FileStorage {
        private boolean saved;
        private boolean deleted;

        @Override
        public String saveFile(String subfolder, String originalFilename, String contentType, byte[] data) {
            saved = true;
            return "/uploads/" + subfolder + "/new.png";
        }

        @Override
        public byte[] readFile(String relativeUrl) {
            return new byte[0];
        }

        @Override
        public void deleteFile(String relativeUrl) {
            deleted = true;
        }
    }
}
