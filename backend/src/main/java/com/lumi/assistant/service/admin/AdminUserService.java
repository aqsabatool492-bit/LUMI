package com.lumi.assistant.service.admin;

import com.lumi.assistant.common.ConflictException;
import com.lumi.assistant.common.ResourceNotFoundException;
import com.lumi.assistant.dto.common.PageResponse;
import com.lumi.assistant.dto.user.UserResponse;
import com.lumi.assistant.entity.Role;
import com.lumi.assistant.entity.User;
import com.lumi.assistant.entity.UserRole;
import com.lumi.assistant.repository.RoleRepository;
import com.lumi.assistant.repository.UserRepository;
import com.lumi.assistant.service.audit.AuditActor;
import com.lumi.assistant.service.audit.AuditService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

/**
 * Admin user management (A2): search, activate/deactivate, role assignment.
 *
 * <p>Last-admin protection: an admin cannot deactivate themselves, cannot
 * deactivate the final active admin, and cannot remove the ADMIN role from the
 * final active admin. Every mutation is audited.</p>
 *
 * <p>Concurrency: every mutation that can change the number of active admins
 * first takes a pessimistic write lock on the ADMIN role row
 * ({@code SELECT ... FOR UPDATE}). All such mutations therefore serialize on
 * that single row, so two concurrent demotions/deactivations cannot both read
 * "more than one active admin" and together remove the last one.</p>
 */
@Service
public class AdminUserService {

    private static final String MODULE = "USER_MANAGEMENT";
    private static final int MAX_PAGE_SIZE = 50;

    /** Roles an admin may assign or remove through this service. */
    private static final Set<String> PERMITTED_ROLES = Set.of(Role.ROLE_USER, Role.ROLE_ADMIN);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final AuditService auditService;

    public AdminUserService(UserRepository userRepository,
                            RoleRepository roleRepository,
                            AuditService auditService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> searchUsers(String q, Boolean active, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by("createdAt").descending());
        String query = (q == null || q.isBlank()) ? null : q.trim();
        Page<User> result = userRepository.search(query, active, pageable);
        return PageResponse.of(result, UserResponse::from);
    }

    @Transactional(readOnly = true)
    public UserResponse getUser(Long userId) {
        User user = userRepository.findByIdWithRoles(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse setActive(Long userId, boolean active, AuditActor actor) {
        // Serialize all admin-count-affecting mutations on the ADMIN role row.
        // Activation is included: activating an existing admin also changes the
        // active-admin count and must not race with a concurrent deactivation.
        lockAdminRole();
        User user = userRepository.findByIdWithRoles(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        if (!active) {
            if (actor != null && userId.equals(actor.actorId())) {
                throw new ConflictException("You cannot deactivate your own account");
            }
            if (isActiveAdmin(user) && userRepository.countActiveAdmins() <= 1) {
                throw new ConflictException("Cannot deactivate the last active admin");
            }
        }
        user.setActive(active);
        auditService.success(actor, active ? "USER_ACTIVATE" : "USER_DEACTIVATE", MODULE,
                "User", userId, "active=" + active);
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse assignRole(Long userId, String roleName, AuditActor actor) {
        requirePermittedRole(roleName);
        if (Role.ROLE_ADMIN.equals(roleName)) {
            lockAdminRole();
        }
        User user = userRepository.findByIdWithRoles(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        Role role = roleRepository.findByRoleName(roleName)
                .orElseThrow(() -> new ResourceNotFoundException("Role", roleName));
        boolean already = user.getUserRoles().stream()
                .anyMatch(ur -> ur.getRole() != null
                        && roleName.equals(ur.getRole().getRoleName()));
        if (already) {
            throw new ConflictException("User already has role " + roleName);
        }
        UserRole ur = new UserRole();
        ur.setRole(role);
        ur.setAssignedBy(actor == null ? null : actor.actorId());
        user.addRole(ur);
        userRepository.save(user);
        auditService.success(actor, "USER_ROLE_ASSIGN", MODULE, "User", userId,
                "Assigned role " + roleName);
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse removeRole(Long userId, String roleName, AuditActor actor) {
        requirePermittedRole(roleName);
        if (Role.ROLE_ADMIN.equals(roleName)) {
            lockAdminRole();
        }
        User user = userRepository.findByIdWithRoles(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        UserRole target = user.getUserRoles().stream()
                .filter(ur -> ur.getRole() != null && roleName.equals(ur.getRole().getRoleName()))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("UserRole", roleName));
        if (Role.ROLE_ADMIN.equals(roleName) && isActiveAdmin(user)
                && userRepository.countActiveAdmins() <= 1) {
            throw new ConflictException("Cannot remove ADMIN from the last active admin");
        }
        user.removeRole(target);
        userRepository.save(user);
        auditService.success(actor, "USER_ROLE_REMOVE", MODULE, "User", userId,
                "Removed role " + roleName);
        return UserResponse.from(user);
    }

    @Transactional(readOnly = true)
    public List<String> listRoles() {
        return roleRepository.findAll().stream().map(Role::getRoleName).sorted().toList();
    }

    /**
     * Takes the pessimistic write lock on the ADMIN role row. The lock is held
     * until this transaction commits, so concurrent admin-affecting mutations
     * run one at a time.
     */
    private void lockAdminRole() {
        roleRepository.findByRoleNameForUpdate(Role.ROLE_ADMIN)
                .orElseThrow(() -> new ResourceNotFoundException("Role", Role.ROLE_ADMIN));
    }

    private static void requirePermittedRole(String roleName) {
        if (roleName == null || !PERMITTED_ROLES.contains(roleName)) {
            throw new IllegalArgumentException("Role is not assignable: " + roleName);
        }
    }

    private static boolean isActiveAdmin(User user) {
        if (!Boolean.TRUE.equals(user.getActive())) {
            return false;
        }
        return user.getUserRoles().stream()
                .anyMatch(ur -> ur.getRole() != null
                        && Role.ROLE_ADMIN.equals(ur.getRole().getRoleName()));
    }
}
