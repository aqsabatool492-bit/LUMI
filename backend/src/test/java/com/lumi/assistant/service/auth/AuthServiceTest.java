package com.lumi.assistant.service.auth;

import com.lumi.assistant.common.ConflictException;
import com.lumi.assistant.dto.auth.AuthResponse;
import com.lumi.assistant.dto.auth.ChangePasswordRequest;
import com.lumi.assistant.dto.auth.LoginRequest;
import com.lumi.assistant.dto.auth.RegisterRequest;
import com.lumi.assistant.entity.Role;
import com.lumi.assistant.entity.User;
import com.lumi.assistant.entity.UserRole;
import com.lumi.assistant.repository.RoleRepository;
import com.lumi.assistant.repository.UserRepository;
import com.lumi.assistant.repository.UserRoleRepository;
import com.lumi.assistant.security.JwtService;
import com.lumi.assistant.service.audit.AuditActor;
import com.lumi.assistant.service.audit.AuditService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AuthServiceTest {

    private UserRepository userRepository;
    private RoleRepository roleRepository;
    private UserRoleRepository userRoleRepository;
    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private AuditService auditService;
    private AuthService service;
    private final AuditActor actor = AuditActor.of(1L, "a@b.c");

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        roleRepository = mock(RoleRepository.class);
        userRoleRepository = mock(UserRoleRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        jwtService = mock(JwtService.class);
        auditService = mock(AuditService.class);
        service = new AuthService(userRepository, roleRepository, userRoleRepository,
                passwordEncoder, jwtService, auditService);
    }

    private static RegisterRequest reg(String email, String password) {
        RegisterRequest r = new RegisterRequest();
        r.setFullName("Alice");
        r.setEmail(email);
        r.setPassword(password);
        return r;
    }

    private static User user(Long id, String email, String hash, boolean active) {
        User u = new User();
        u.setUserId(id);
        u.setEmail(email);
        u.setPasswordHash(hash);
        u.setActive(active);
        return u;
    }

    @Test
    void registerNormalizesEmailAndAssignsUserRole() {
        when(userRepository.existsByEmail("alice@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Passw0rd!")).thenReturn("hash");
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setUserId(5L);
            return u;
        });
        Role role = new Role();
        role.setRoleId(1L);
        role.setRoleName("USER");
        when(roleRepository.findByRoleName("USER")).thenReturn(Optional.of(role));
        when(jwtService.generateAccessToken(eq(5L), eq("alice@example.com"), anyList()))
                .thenReturn("token");
        when(jwtService.getAccessTokenExpirySeconds()).thenReturn(3600L);

        AuthResponse out = service.register(reg("  Alice@Example.COM ", "Passw0rd!"), actor);

        assertEquals("token", out.getAccessToken());
        assertEquals("alice@example.com", out.getUser().getEmail());
        verify(userRoleRepository).save(any(UserRole.class));
        verify(auditService).success(eq(actor), eq("REGISTER"), anyString(), anyString(), eq(5L), anyString());
    }

    @Test
    void registerRejectsDuplicateEmail() {
        when(userRepository.existsByEmail("alice@example.com")).thenReturn(true);
        assertThrows(ConflictException.class,
                () -> service.register(reg("alice@example.com", "Passw0rd!"), actor));
        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    void registerMapsConcurrentDuplicateEmailToConflict() {
        when(userRepository.existsByEmail("alice@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Passw0rd!")).thenReturn("hash");
        when(userRepository.saveAndFlush(any(User.class)))
                .thenThrow(new org.springframework.dao.DataIntegrityViolationException("dup"));
        assertThrows(ConflictException.class,
                () -> service.register(reg("alice@example.com", "Passw0rd!"), actor));
    }

    @Test
    void registerRejectsWeakPassword() {
        assertThrows(IllegalArgumentException.class,
                () -> service.register(reg("alice@example.com", "short"), actor));
        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    void loginRejectsUnknownEmailWithGenericError() {
        when(userRepository.findByEmailWithRoles("nobody@example.com")).thenReturn(Optional.empty());
        LoginRequest req = new LoginRequest();
        req.setEmail("nobody@example.com");
        req.setPassword("Passw0rd!");
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.login(req, actor));
        assertEquals("Invalid email or password", ex.getMessage());
    }

    @Test
    void failedLoginAuditUsesNormalizedEmailAndNeverPassword() {
        when(userRepository.findByEmailWithRoles("alice@example.com")).thenReturn(Optional.empty());
        LoginRequest req = new LoginRequest();
        req.setEmail("  Alice@Example.COM ");
        req.setPassword("SuperSecret!123");
        assertThrows(IllegalArgumentException.class, () -> service.login(req, actor));

        org.mockito.ArgumentCaptor<AuditActor> captor =
                org.mockito.ArgumentCaptor.forClass(AuditActor.class);
        verify(auditService).failure(captor.capture(), eq("LOGIN"), eq("AUTH"),
                eq("User"), isNull(), anyString());
        assertEquals("alice@example.com", captor.getValue().actorEmail());
        assertFalse(captor.getValue().actorEmail().contains("SuperSecret"));
    }

    @Test
    void loginRejectsWrongPassword() {
        User u = user(5L, "alice@example.com", "hash", true);
        when(userRepository.findByEmailWithRoles("alice@example.com")).thenReturn(Optional.of(u));
        when(passwordEncoder.matches("wrong", "hash")).thenReturn(false);
        LoginRequest req = new LoginRequest();
        req.setEmail("alice@example.com");
        req.setPassword("wrong");
        assertThrows(IllegalArgumentException.class, () -> service.login(req, actor));
        verify(jwtService, never()).generateAccessToken(any(), any(), any());
    }

    @Test
    void loginRejectsInactiveAccount() {
        User u = user(5L, "alice@example.com", "hash", false);
        when(userRepository.findByEmailWithRoles("alice@example.com")).thenReturn(Optional.of(u));
        LoginRequest req = new LoginRequest();
        req.setEmail("alice@example.com");
        req.setPassword("Passw0rd!");
        assertThrows(IllegalArgumentException.class, () -> service.login(req, actor));
    }

    @Test
    void loginSucceedsAndUpdatesLastLogin() {
        User u = user(5L, "alice@example.com", "hash", true);
        Role role = new Role();
        role.setRoleName("USER");
        UserRole ur = new UserRole();
        ur.setRole(role);
        u.addRole(ur);
        when(userRepository.findByEmailWithRoles("alice@example.com")).thenReturn(Optional.of(u));
        when(passwordEncoder.matches("Passw0rd!", "hash")).thenReturn(true);
        when(jwtService.generateAccessToken(eq(5L), eq("alice@example.com"), anyList()))
                .thenReturn("token");
        when(jwtService.getAccessTokenExpirySeconds()).thenReturn(3600L);
        LoginRequest req = new LoginRequest();
        req.setEmail("ALICE@example.com");
        req.setPassword("Passw0rd!");

        AuthResponse out = service.login(req, actor);

        assertEquals("token", out.getAccessToken());
        assertNotNull(u.getLastLoginAt());
        verify(userRepository).save(u);
    }

    @Test
    void changePasswordRejectsWrongCurrentPassword() {
        User u = user(5L, "alice@example.com", "hash", true);
        when(userRepository.findById(5L)).thenReturn(Optional.of(u));
        when(passwordEncoder.matches("wrong", "hash")).thenReturn(false);
        ChangePasswordRequest req = new ChangePasswordRequest();
        req.setCurrentPassword("wrong");
        req.setNewPassword("NewPassw0rd!");
        assertThrows(IllegalArgumentException.class,
                () -> service.changePassword(5L, req, actor));
        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    void changePasswordUpdatesHash() {
        User u = user(5L, "alice@example.com", "hash", true);
        when(userRepository.findById(5L)).thenReturn(Optional.of(u));
        when(passwordEncoder.matches("OldPassw0rd!", "hash")).thenReturn(true);
        when(passwordEncoder.encode("NewPassw0rd!")).thenReturn("newhash");
        ChangePasswordRequest req = new ChangePasswordRequest();
        req.setCurrentPassword("OldPassw0rd!");
        req.setNewPassword("NewPassw0rd!");
        service.changePassword(5L, req, actor);
        assertEquals("newhash", u.getPasswordHash());
        verify(userRepository).save(u);
    }
}
