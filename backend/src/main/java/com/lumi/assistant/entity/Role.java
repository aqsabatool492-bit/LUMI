package com.lumi.assistant.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/**
 * Maps to Oracle table ROLES.
 * role_name is constrained to USER / ADMIN by ck_roles_name.
 *
 * <p>Inverse side of USER_ROLES. No cascade on either side: UserRole owns the
 * association, so deleting a UserRole never deletes a Role. The fixed system
 * roles (USER, ADMIN) are protected from accidental deletion by {@link #isSystemRole()}
 * and the {@code @PreRemove} guard below; the DB-level ON DELETE CASCADE on
 * fk_user_roles_role only applies when a role row is forcibly removed outside JPA.</p>
 */
@Entity
@Table(name = "roles")
public class Role {

    /** System roles seeded in 02_seed.sql and constrained by ck_roles_name. */
    public static final String ROLE_USER = "USER";
    public static final String ROLE_ADMIN = "ADMIN";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "role_id")
    private Long roleId;

    @Column(name = "role_name", nullable = false, length = 50, unique = true)
    private String roleName;

    @Column(name = "description", length = 255)
    private String description;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "role", fetch = FetchType.LAZY)
    private Set<UserRole> userRoles = new HashSet<>();

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }

    /** True for the fixed USER / ADMIN roles, which must never be deleted. */
    public boolean isSystemRole() {
        return ROLE_USER.equals(roleName) || ROLE_ADMIN.equals(roleName);
    }

    @PreRemove
    void guardSystemRoleDelete() {
        if (isSystemRole()) {
            throw new IllegalStateException(
                    "System role '" + roleName + "' is protected and cannot be deleted.");
        }
    }

    public Long getRoleId() { return roleId; }
    public void setRoleId(Long roleId) { this.roleId = roleId; }

    public String getRoleName() { return roleName; }
    public void setRoleName(String roleName) { this.roleName = roleName; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    /** Unmodifiable view — role assignments are owned by UserRole. */
    public Set<UserRole> getUserRoles() { return Set.copyOf(userRoles); }
}
