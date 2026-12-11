package org.delcom.ifs25011springbootcatatankuliah.domain.model;

import java.time.Instant;
import java.util.Objects;

public class User {

    private Long id;
    private String uid;
    private String username;
    private String email;
    private String fullName;
    private String passwordHash;
    private Role role;
    private String avatarPath;
    private Instant createdAt;
    private Instant updatedAt;

    public User() {
    }

    @SuppressWarnings("java:S107") // Konstruktor penuh sengaja memetakan satu baris tabel users.
    public User(
            Long id,
            String uid,
            String username,
            String email,
            String fullName,
            String passwordHash,
            Role role,
            String avatarPath,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = id;
        this.uid = uid;
        this.username = username;
        this.email = email;
        this.fullName = fullName;
        this.passwordHash = passwordHash;
        this.role = role != null ? role : Role.USER;
        this.avatarPath = avatarPath;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUid() {
        return uid;
    }

    public void setUid(String uid) {
        this.uid = uid;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role != null ? role : Role.USER;
    }

    public String getAvatarPath() {
        return avatarPath;
    }

    public void setAvatarPath(String avatarPath) {
        this.avatarPath = avatarPath;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof User other)) return false;
        return Objects.equals(id, other.id) && Objects.equals(uid, other.uid);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, uid);
    }
}
