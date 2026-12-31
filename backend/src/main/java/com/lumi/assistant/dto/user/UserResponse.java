package com.lumi.assistant.dto.user;

import com.lumi.assistant.entity.User;

import java.time.LocalDateTime;
import java.util.List;

/** Safe user representation — never includes passwordHash. */
public class UserResponse {

    private Long userId;
    private String fullName;
    private String email;
    private String phone;
    private String bio;
    private String avatarUrl;
    private Boolean active;
    private Boolean emailVerified;
    private LocalDateTime lastLoginAt;
    private LocalDateTime createdAt;
    private List<String> roles;

    public static UserResponse from(User u) {
        UserResponse r = new UserResponse();
        r.userId = u.getUserId();
        r.fullName = u.getFullName();
        r.email = u.getEmail();
        r.phone = u.getPhone();
        r.bio = u.getBio();
        r.avatarUrl = u.getAvatarUrl();
        r.active = u.getActive();
        r.emailVerified = u.getEmailVerified();
        r.lastLoginAt = u.getLastLoginAt();
        r.createdAt = u.getCreatedAt();
        r.roles = u.getUserRoles() == null ? List.of()
                : u.getUserRoles().stream()
                    .filter(ur -> ur.getRole() != null && ur.getRole().getRoleName() != null)
                    .map(ur -> ur.getRole().getRoleName())
                    .sorted().toList();
        return r;
    }

    public Long getUserId() { return userId; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getBio() { return bio; }
    public String getAvatarUrl() { return avatarUrl; }
    public Boolean getActive() { return active; }
    public Boolean getEmailVerified() { return emailVerified; }
    public LocalDateTime getLastLoginAt() { return lastLoginAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public List<String> getRoles() { return roles; }
}
