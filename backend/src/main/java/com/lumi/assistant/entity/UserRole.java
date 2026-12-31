package com.lumi.assistant.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Maps to Oracle table USER_ROLES (join table with its own surrogate key).
 *
 * <p>This is the OWNING side of the User <-> Role association and the single
 * entity through which USER_ROLES rows are inserted, updated and deleted.
 * The unique constraint uq_user_roles (user_id, role_id) prevents duplicate
 * assignments at database level; {@link User#addRole(UserRole)} prevents them
 * at the service level.</p>
 *
 * <p>Both ManyToOne associations are LAZY and have NO cascade: deleting or
 * removing a UserRole never deletes the referenced Role.</p>
 */
@Entity
@Table(name = "user_roles",
        uniqueConstraints = @UniqueConstraint(name = "uq_user_roles", columnNames = {"user_id", "role_id"}))
public class UserRole {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_role_id")
    private Long userRoleId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;

    @Column(name = "assigned_at", nullable = false, updatable = false)
    private LocalDateTime assignedAt;

    /**
     * FK fk_user_roles_assigned_by -> USERS(user_id) ON DELETE SET NULL.
     * Kept as a plain id to avoid a second User association on this entity.
     */
    @Column(name = "assigned_by")
    private Long assignedBy;

    @PrePersist
    void onCreate() {
        if (assignedAt == null) assignedAt = LocalDateTime.now();
    }

    public Long getUserRoleId() { return userRoleId; }
    public void setUserRoleId(Long userRoleId) { this.userRoleId = userRoleId; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }

    public LocalDateTime getAssignedAt() { return assignedAt; }
    public void setAssignedAt(LocalDateTime assignedAt) { this.assignedAt = assignedAt; }

    public Long getAssignedBy() { return assignedBy; }
    public void setAssignedBy(Long assignedBy) { this.assignedBy = assignedBy; }
}
