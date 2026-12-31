package com.lumi.assistant.service;

import com.lumi.assistant.common.ResourceNotFoundException;
import com.lumi.assistant.dto.user.UpdateProfileRequest;
import com.lumi.assistant.entity.User;
import com.lumi.assistant.repository.UserRepository;
import com.lumi.assistant.service.audit.AuditActor;
import com.lumi.assistant.service.audit.AuditService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class UserProfileServiceTest {

    private UserRepository userRepository;
    private AuditService auditService;
    private UserProfileService service;
    private final AuditActor actor = AuditActor.of(7L, "alice@example.com");

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        auditService = mock(AuditService.class);
        service = new UserProfileService(userRepository, auditService);
    }

    private static User user() {
        User u = new User();
        u.setUserId(7L);
        u.setEmail("alice@example.com");
        u.setFullName("Alice");
        u.setPasswordHash("hash");
        return u;
    }

    @Test
    void getProfileMissingIsNotFound() {
        when(userRepository.findByIdWithRoles(7L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.getProfile(7L));
    }

    @Test
    void getProfileNeverExposesPasswordHash() {
        when(userRepository.findByIdWithRoles(7L)).thenReturn(Optional.of(user()));
        var out = service.getProfile(7L);
        assertEquals("alice@example.com", out.getEmail());
        assertFalse(out.toString().contains("hash"));
    }

    @Test
    void updateProfileTrimsAndNullsBlankFields() {
        User u = user();
        when(userRepository.findByIdWithRoles(7L)).thenReturn(Optional.of(u));
        UpdateProfileRequest r = new UpdateProfileRequest();
        r.setFullName("  Alice Smith  ");
        r.setPhone("   ");
        r.setBio("  hi  ");
        r.setAvatarUrl(null);
        var out = service.updateProfile(7L, r, actor);
        assertEquals("Alice Smith", out.getFullName());
        assertNull(out.getPhone());
        assertEquals("hi", out.getBio());
        assertNull(out.getAvatarUrl());
        verify(auditService).success(eq(actor), eq("PROFILE_UPDATE"), anyString(), anyString(), eq(7L), anyString());
    }

    @Test
    void updateProfileMissingIsNotFound() {
        when(userRepository.findByIdWithRoles(7L)).thenReturn(Optional.empty());
        UpdateProfileRequest r = new UpdateProfileRequest();
        r.setFullName("Alice");
        assertThrows(ResourceNotFoundException.class, () -> service.updateProfile(7L, r, actor));
    }
}
