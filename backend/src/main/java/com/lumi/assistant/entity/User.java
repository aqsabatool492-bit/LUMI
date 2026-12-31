package com.lumi.assistant.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Maps to Oracle table USERS.
 * Booleans are NUMBER(1) in Oracle -> mapped as Boolean.
 * email is stored lowercase (enforced by ck_users_email_lower + trigger).
 *
 * <p>Role assignments are owned by {@link UserRole} (the USER_ROLES join table
 * with its own surrogate key and assigned_at/assigned_by columns). This entity
 * only maps the inverse side via {@code mappedBy = "user"}; it never writes
 * USER_ROLES directly and exposes no collection setter, so the collection can
 * only be changed through {@link #addRole(UserRole)} / {@link #removeRole(UserRole)},
 * which keep both sides of the association in sync.</p>
 */
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @Column(name = "email", nullable = false, length = 190, unique = true)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "phone", length = 30)
    private String phone;

    @Column(name = "bio", length = 500)
    private String bio;

    @Column(name = "avatar_url", length = 500)
    private String avatarUrl;

    @Column(name = "is_active", nullable = false)
    private Boolean active = Boolean.TRUE;

    @Column(name = "email_verified", nullable = false)
    private Boolean emailVerified = Boolean.FALSE;

    @Column(name = "last_login_at")
    private LocalDateTime lastLoginAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    /**
     * Inverse side of USER_ROLES. LAZY by default; authentication loads it
     * explicitly via a join fetch (see UserRepository.findByEmailWithRoles).
     * cascade = ALL + orphanRemoval lets a User aggregate manage its role rows,
     * but the owning side is always UserRole.
     */
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true,
            fetch = FetchType.LAZY)
    private Set<UserRole> userRoles = new HashSet<>();

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) createdAt = now;
        if (updatedAt == null) updatedAt = now;
        if (active == null) active = Boolean.TRUE;
        if (emailVerified == null) emailVerified = Boolean.FALSE;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    /**
     * Adds a role assignment, keeping the owning side (UserRole.user) in sync.
     * Rejects a second assignment of the same role — the database also protects
     * this with uq_user_roles (user_id, role_id).
     *
     * @throws IllegalArgumentException if the assignment is null or its role is null
     * @throws IllegalStateException    if this user already has that role
     */
    public void addRole(UserRole userRole) {
        Objects.requireNonNull(userRole, "userRole must not be null");
        Objects.requireNonNull(userRole.getRole(), "userRole.role must not be null");
        for (UserRole existing : userRoles) {
            if (sameRole(existing, userRole)) {
                throw new IllegalStateException(
                        "User " + userId + " already has role " + userRole.getRole().getRoleName());
            }
        }
        userRoles.add(userRole);
        userRole.setUser(this);
    }

    /**
     * Removes a role assignment. orphanRemoval deletes the USER_ROLES row;
     * the Role itself is never deleted (UserRole has no cascade to Role).
     */
    public void removeRole(UserRole userRole) {
        if (userRole == null) {
            return;
        }
        if (userRoles.remove(userRole)) {
            userRole.setUser(null);
        }
    }

    private static boolean sameRole(UserRole a, UserRole b) {
        if (a == b) {
            return true;
        }
        Role ra = a.getRole();
        Role rb = b.getRole();
        if (ra == null || rb == null) {
            return false;
        }
        if (ra.getRoleId() != null && rb.getRoleId() != null) {
            return ra.getRoleId().equals(rb.getRoleId());
        }
        return ra.getRoleName() != null && ra.getRoleName().equals(rb.getRoleName());
    }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }

    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }

    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }

    public Boolean getEmailVerified() { return emailVerified; }
    public void setEmailVerified(Boolean emailVerified) { this.emailVerified = emailVerified; }

    public LocalDateTime getLastLoginAt() { return lastLoginAt; }
    public void setLastLoginAt(LocalDateTime lastLoginAt) { this.lastLoginAt = lastLoginAt; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    /** Unmodifiable view — change roles only through addRole()/removeRole(). */
    public Set<UserRole> getUserRoles() { return Set.copyOf(userRoles); }
}
