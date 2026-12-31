package com.lumi.assistant.service;

import com.lumi.assistant.common.ResourceNotFoundException;
import com.lumi.assistant.dto.user.UpdateProfileRequest;
import com.lumi.assistant.dto.user.UserResponse;
import com.lumi.assistant.entity.User;
import com.lumi.assistant.repository.UserRepository;
import com.lumi.assistant.service.audit.AuditActor;
import com.lumi.assistant.service.audit.AuditService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * User account profile (U1). All operations are scoped to the authenticated
 * user id supplied by the controller from the JWT principal — the service never
 * accepts a target user id from the request body.
 */
@Service
public class UserProfileService {

    private static final String MODULE = "ACCOUNT";

    private final UserRepository userRepository;
    private final AuditService auditService;

    public UserProfileService(UserRepository userRepository, AuditService auditService) {
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public UserResponse getProfile(Long userId) {
        User user = userRepository.findByIdWithRoles(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse updateProfile(Long userId, UpdateProfileRequest req, AuditActor actor) {
        User user = userRepository.findByIdWithRoles(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        user.setFullName(req.getFullName().trim());
        user.setPhone(trimToNull(req.getPhone()));
        user.setBio(trimToNull(req.getBio()));
        user.setAvatarUrl(trimToNull(req.getAvatarUrl()));
        auditService.success(actor, "PROFILE_UPDATE", MODULE, "User", userId,
                "Updated own profile");
        return UserResponse.from(user);
    }

    private static String trimToNull(String value) {
        if (value == null) return null;
        String t = value.trim();
        return t.isEmpty() ? null : t;
    }
}
