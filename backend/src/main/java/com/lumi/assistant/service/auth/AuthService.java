package com.lumi.assistant.service.auth;

import com.lumi.assistant.common.ConflictException;
import com.lumi.assistant.common.EmailNormalizer;
import com.lumi.assistant.common.PasswordPolicy;
import com.lumi.assistant.common.ResourceNotFoundException;
import com.lumi.assistant.dto.auth.AuthResponse;
import com.lumi.assistant.dto.auth.ChangePasswordRequest;
import com.lumi.assistant.dto.auth.LoginRequest;
import com.lumi.assistant.dto.auth.RegisterRequest;
import com.lumi.assistant.dto.user.UserResponse;
import com.lumi.assistant.entity.Role;
import com.lumi.assistant.entity.User;
import com.lumi.assistant.entity.UserRole;
import com.lumi.assistant.repository.RoleRepository;
import com.lumi.assistant.repository.UserRepository;
import com.lumi.assistant.repository.UserRoleRepository;
import com.lumi.assistant.security.JwtService;
import com.lumi.assistant.service.audit.AuditActor;
import com.lumi.assistant.service.audit.AuditService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Authentication business logic (Phase 3B): registration, login and
 * change-password.
 *
 * <p>Security properties:</p>
 * <ul>
 *   <li>Emails are normalized with {@link EmailNormalizer} (trim + lower-case)
 *       before lookup or storage, matching the DB trigger and
 *       {@code ck_users_email_lower}.</li>
 *   <li>Passwords are hashed with the application's BCrypt encoder; the raw
 *       password is never stored or logged.</li>
 *   <li>Login returns the same generic error for an unknown email, a wrong
 *       password and a deactivated account, so account existence is not
 *       revealed.</li>
 *   <li>Registration assigns the fixed {@code USER} role through
 *       {@link UserRoleRepository} (the single write path for USER_ROLES).</li>
 * </ul>
 */
@Service
public class AuthService {

    private static final String MODULE = "AUTH";
    private static final String INVALID_CREDENTIALS = "Invalid email or password";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditService auditService;

    public AuthService(UserRepository userRepository,
                       RoleRepository roleRepository,
                       UserRoleRepository userRoleRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       AuditService auditService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.userRoleRepository = userRoleRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.auditService = auditService;
    }

    /**
     * Registers a new account with the USER role and returns a JWT.
     *
     * @throws ConflictException if the normalized email is already registered
     * @throws IllegalArgumentException if the password fails {@link PasswordPolicy}
     */
    @Transactional
    public AuthResponse register(RegisterRequest req, AuditActor actor) {
        String email = EmailNormalizer.normalize(req.getEmail());
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email is required");
        }
        if (!PasswordPolicy.isStrong(req.getPassword())) {
            throw new IllegalArgumentException("Password does not meet the strength requirements");
        }
        String fullName = req.getFullName() == null ? null : req.getFullName().trim();
        if (fullName == null || fullName.isEmpty()) {
            throw new IllegalArgumentException("Full name is required");
        }
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("An account with this email already exists");
        }

        User user = new User();
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        user.setPhone(trimToNull(req.getPhone()));
        user.setActive(Boolean.TRUE);
        user.setEmailVerified(Boolean.FALSE);
        try {
            user = userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            // A concurrent registration took the same email between the
            // existsByEmail check and the insert (uq_users_email).
            throw new ConflictException("An account with this email already exists");
        }

        Role userRole = roleRepository.findByRoleName(Role.ROLE_USER)
                .orElseThrow(() -> new IllegalStateException("USER role is not seeded"));
        UserRole assignment = new UserRole();
        assignment.setUser(user);
        assignment.setRole(userRole);
        assignment.setAssignedBy(user.getUserId());
        userRoleRepository.save(assignment);

        auditService.success(actor, "REGISTER", MODULE, "User", user.getUserId(),
                "Registered account " + email);

        return issueToken(user, List.of(Role.ROLE_USER));
    }

    /**
     * Authenticates an email/password pair and returns a JWT.
     *
     * @throws IllegalArgumentException with a generic message for any failure
     */
    @Transactional
    public AuthResponse login(LoginRequest req, AuditActor actor) {
        String email = EmailNormalizer.normalize(req.getEmail());
        // Audit the normalized email only; never the password or any token.
        AuditActor loginActor = new AuditActor(
                actor == null ? null : actor.actorId(),
                email == null ? "unknown" : email,
                actor == null ? null : actor.ipAddress(),
                actor == null ? null : actor.userAgent());
        User user = email == null ? null
                : userRepository.findByEmailWithRoles(email).orElse(null);
        if (user == null
                || !Boolean.TRUE.equals(user.getActive())
                || !passwordEncoder.matches(req.getPassword(), user.getPasswordHash())) {
            auditService.failure(loginActor, "LOGIN", MODULE, "User", null,
                    "Failed login attempt");
            throw new IllegalArgumentException(INVALID_CREDENTIALS);
        }

        user.setLastLoginAt(LocalDateTime.now());
        userRepository.save(user);

        List<String> roles = user.getUserRoles().stream()
                .filter(ur -> ur.getRole() != null && ur.getRole().getRoleName() != null)
                .map(ur -> ur.getRole().getRoleName())
                .sorted()
                .toList();

        auditService.success(actor, "LOGIN", MODULE, "User", user.getUserId(),
                "Successful login");
        return issueToken(user, roles);
    }

    /**
     * Changes the authenticated user's password after verifying the current one.
     *
     * @throws ResourceNotFoundException if the user no longer exists
     * @throws IllegalArgumentException if the current password is wrong or the
     *                                  new password fails {@link PasswordPolicy}
     */
    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest req, AuditActor actor) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        if (!passwordEncoder.matches(req.getCurrentPassword(), user.getPasswordHash())) {
            auditService.failure(actor, "PASSWORD_CHANGE", MODULE, "User", userId,
                    "Current password did not match");
            throw new IllegalArgumentException("Current password is incorrect");
        }
        if (!PasswordPolicy.isStrong(req.getNewPassword())) {
            throw new IllegalArgumentException("Password does not meet the strength requirements");
        }
        user.setPasswordHash(passwordEncoder.encode(req.getNewPassword()));
        userRepository.save(user);
        auditService.success(actor, "PASSWORD_CHANGE", MODULE, "User", userId,
                "Changed own password");
    }

    private AuthResponse issueToken(User user, List<String> roles) {
        String token = jwtService.generateAccessToken(user.getUserId(), user.getEmail(), roles);
        return new AuthResponse(token, jwtService.getAccessTokenExpirySeconds(),
                UserResponse.from(user));
    }

    private static String trimToNull(String value) {
        if (value == null) return null;
        String t = value.trim();
        return t.isEmpty() ? null : t;
    }
}
