package com.lumi.assistant.service.admin;

import com.lumi.assistant.common.ConflictException;
import com.lumi.assistant.common.ResourceNotFoundException;
import com.lumi.assistant.entity.Role;
import com.lumi.assistant.entity.User;
import com.lumi.assistant.entity.UserRole;
import com.lumi.assistant.repository.RoleRepository;
import com.lumi.assistant.repository.UserRepository;
import com.lumi.assistant.service.audit.AuditActor;
import com.lumi.assistant.service.audit.AuditService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AdminUserServiceTest {

    private UserRepository userRepository;
    private RoleRepository roleRepository;
    private AuditService auditService;
    private AdminUserService service;
    private final AuditActor actor = AuditActor.of(1L, "admin@example.com");

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        roleRepository = mock(RoleRepository.class);
        auditService = mock(AuditService.class);
        when(roleRepository.findByRoleNameForUpdate("ADMIN"))
                .thenReturn(Optional.of(role("ADMIN")));
        service = new AdminUserService(userRepository, roleRepository, auditService);
    }

    private static Role role(String name) {
        Role r = new Role();
        r.setRoleId(name.equals("ADMIN") ? 2L : 1L);
        r.setRoleName(name);
        return r;
    }

    private static User user(Long id, boolean active, String... roles) {
        User u = new User();
        u.setUserId(id);
        u.setEmail("u" + id + "@example.com");
        u.setFullName("User " + id);
        u.setActive(active);
        for (String rn : roles) {
            UserRole ur = new UserRole();
            ur.setRole(role(rn));
            u.addRole(ur);
        }
        return u;
    }

    @Test
    void searchClampsPageSizeAndTrims() {
        when(userRepository.search(eq("ali"), isNull(), any()))
                .thenReturn(new PageImpl<>(List.of(user(2L, true, "USER")), PageRequest.of(0, 50), 1));
        var r = service.searchUsers(" ali ", null, -2, 500);
        assertEquals(50, r.getSize());
        assertEquals(1, r.getContent().size());
    }

    @Test
    void getUserMissingIsNotFound() {
        when(userRepository.findByIdWithRoles(9L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.getUser(9L));
    }

    @Test
    void adminCannotDeactivateSelf() {
        when(userRepository.findByIdWithRoles(1L)).thenReturn(Optional.of(user(1L, true, "ADMIN")));
        assertThrows(ConflictException.class, () -> service.setActive(1L, false, actor));
    }

    @Test
    void cannotDeactivateLastActiveAdmin() {
        when(userRepository.findByIdWithRoles(2L)).thenReturn(Optional.of(user(2L, true, "ADMIN")));
        when(userRepository.countActiveAdmins()).thenReturn(1L);
        assertThrows(ConflictException.class, () -> service.setActive(2L, false, actor));
    }

    @Test
    void canDeactivateAdminWhenAnotherActiveAdminExists() {
        User u = user(2L, true, "ADMIN");
        when(userRepository.findByIdWithRoles(2L)).thenReturn(Optional.of(u));
        when(userRepository.countActiveAdmins()).thenReturn(2L);
        var out = service.setActive(2L, false, actor);
        assertEquals(Boolean.FALSE, out.getActive());
        verify(auditService).success(eq(actor), eq("USER_DEACTIVATE"), anyString(), anyString(), eq(2L), anyString());
    }

    @Test
    void canDeactivateRegularUser() {
        User u = user(3L, true, "USER");
        when(userRepository.findByIdWithRoles(3L)).thenReturn(Optional.of(u));
        assertEquals(Boolean.FALSE, service.setActive(3L, false, actor).getActive());
        verify(userRepository, never()).countActiveAdmins();
    }

    @Test
    void activateUserAudits() {
        User u = user(3L, false, "USER");
        when(userRepository.findByIdWithRoles(3L)).thenReturn(Optional.of(u));
        assertEquals(Boolean.TRUE, service.setActive(3L, true, actor).getActive());
        verify(auditService).success(eq(actor), eq("USER_ACTIVATE"), anyString(), anyString(), eq(3L), anyString());
    }

    @Test
    void assignRoleRejectsDuplicate() {
        when(userRepository.findByIdWithRoles(3L)).thenReturn(Optional.of(user(3L, true, "USER")));
        when(roleRepository.findByRoleName("USER")).thenReturn(Optional.of(role("USER")));
        assertThrows(ConflictException.class, () -> service.assignRole(3L, "USER", actor));
    }

    @Test
    void assignRoleAddsAndSaves() {
        User u = user(3L, true, "USER");
        when(userRepository.findByIdWithRoles(3L)).thenReturn(Optional.of(u));
        when(roleRepository.findByRoleName("ADMIN")).thenReturn(Optional.of(role("ADMIN")));
        var out = service.assignRole(3L, "ADMIN", actor);
        assertTrue(out.getRoles().contains("ADMIN"));
        verify(userRepository).save(u);
        verify(auditService).success(eq(actor), eq("USER_ROLE_ASSIGN"), anyString(), anyString(), eq(3L), anyString());
    }

    @Test
    void assignPermittedRoleMissingInDatabaseIsNotFound() {
        when(userRepository.findByIdWithRoles(3L)).thenReturn(Optional.of(user(3L, true, "USER")));
        when(roleRepository.findByRoleName("ADMIN")).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.assignRole(3L, "ADMIN", actor));
    }

    @Test
    void cannotRemoveAdminFromLastActiveAdmin() {
        when(userRepository.findByIdWithRoles(2L)).thenReturn(Optional.of(user(2L, true, "ADMIN")));
        when(userRepository.countActiveAdmins()).thenReturn(1L);
        assertThrows(ConflictException.class, () -> service.removeRole(2L, "ADMIN", actor));
    }

    @Test
    void removeRoleRemovesAndSaves() {
        User u = user(2L, true, "ADMIN", "USER");
        when(userRepository.findByIdWithRoles(2L)).thenReturn(Optional.of(u));
        when(userRepository.countActiveAdmins()).thenReturn(2L);
        var out = service.removeRole(2L, "ADMIN", actor);
        assertFalse(out.getRoles().contains("ADMIN"));
        verify(userRepository).save(u);
    }

    @Test
    void removeMissingRoleIsNotFound() {
        when(userRepository.findByIdWithRoles(3L)).thenReturn(Optional.of(user(3L, true, "USER")));
        assertThrows(ResourceNotFoundException.class, () -> service.removeRole(3L, "ADMIN", actor));
    }

    @Test
    void deactivationTakesAdminRoleLockBeforeCounting() {
        User u = user(2L, true, "ADMIN");
        when(userRepository.findByIdWithRoles(2L)).thenReturn(Optional.of(u));
        when(userRepository.countActiveAdmins()).thenReturn(2L);
        service.setActive(2L, false, actor);
        var order = inOrder(roleRepository, userRepository);
        order.verify(roleRepository).findByRoleNameForUpdate("ADMIN");
        order.verify(userRepository).countActiveAdmins();
    }

    @Test
    void activationTakesAdminRoleLock() {
        User u = user(3L, false, "ADMIN");
        when(userRepository.findByIdWithRoles(3L)).thenReturn(Optional.of(u));
        service.setActive(3L, true, actor);
        verify(roleRepository).findByRoleNameForUpdate("ADMIN");
    }

    @Test
    void activationTakesAdminRoleLockBeforeLoadingUser() {
        User u = user(3L, false, "ADMIN");
        when(userRepository.findByIdWithRoles(3L)).thenReturn(Optional.of(u));
        service.setActive(3L, true, actor);
        var order = inOrder(roleRepository, userRepository);
        order.verify(roleRepository).findByRoleNameForUpdate("ADMIN");
        order.verify(userRepository).findByIdWithRoles(3L);
    }

    @Test
    void concurrentAdminRoleRemovalsCannotRemoveLastAdmin() {
        // Two active admins; both requests try to remove ADMIN from a different admin.
        // The ADMIN role row lock serializes them: the first succeeds, the second
        // sees countActiveAdmins() == 1 and is rejected.
        User adminA = user(2L, true, "ADMIN", "USER");
        User adminB = user(3L, true, "ADMIN", "USER");
        when(userRepository.findByIdWithRoles(2L)).thenReturn(Optional.of(adminA));
        when(userRepository.findByIdWithRoles(3L)).thenReturn(Optional.of(adminB));
        when(userRepository.countActiveAdmins()).thenReturn(2L, 1L);

        service.removeRole(2L, "ADMIN", actor);
        assertThrows(ConflictException.class, () -> service.removeRole(3L, "ADMIN", actor));
        verify(roleRepository, times(2)).findByRoleNameForUpdate("ADMIN");
    }

    @Test
    void concurrentActivationAndDeactivationSerializeOnAdminRoleLock() {
        // One request activates an admin, another deactivates a different admin.
        // Both take the ADMIN role lock before reading the active-admin count.
        User inactiveAdmin = user(2L, false, "ADMIN");
        User activeAdmin = user(3L, true, "ADMIN");
        when(userRepository.findByIdWithRoles(2L)).thenReturn(Optional.of(inactiveAdmin));
        when(userRepository.findByIdWithRoles(3L)).thenReturn(Optional.of(activeAdmin));
        when(userRepository.countActiveAdmins()).thenReturn(1L);

        service.setActive(2L, true, actor);
        assertThrows(ConflictException.class, () -> service.setActive(3L, false, actor));
        verify(roleRepository, times(2)).findByRoleNameForUpdate("ADMIN");
    }

    @Test
    void removeAdminRoleTakesAdminRoleLock() {
        User u = user(2L, true, "ADMIN", "USER");
        when(userRepository.findByIdWithRoles(2L)).thenReturn(Optional.of(u));
        when(userRepository.countActiveAdmins()).thenReturn(2L);
        service.removeRole(2L, "ADMIN", actor);
        verify(roleRepository).findByRoleNameForUpdate("ADMIN");
    }

    @Test
    void assignAdminRoleTakesAdminRoleLock() {
        User u = user(3L, true, "USER");
        when(userRepository.findByIdWithRoles(3L)).thenReturn(Optional.of(u));
        when(roleRepository.findByRoleName("ADMIN")).thenReturn(Optional.of(role("ADMIN")));
        service.assignRole(3L, "ADMIN", actor);
        verify(roleRepository).findByRoleNameForUpdate("ADMIN");
    }

    @Test
    void assignRoleRejectsNonPermittedRole() {
        assertThrows(IllegalArgumentException.class, () -> service.assignRole(3L, "SUPER", actor));
        verify(roleRepository, never()).findByRoleName(anyString());
    }

    @Test
    void removeRoleRejectsNonPermittedRole() {
        assertThrows(IllegalArgumentException.class, () -> service.removeRole(3L, "SUPER", actor));
    }

    @Test
    void concurrentDemotionsCannotRemoveLastAdmin() {
        // Two admins; both requests try to deactivate a different admin.
        // The ADMIN role row lock serializes them: the first succeeds, the second
        // sees countActiveAdmins() == 1 and is rejected.
        User adminA = user(2L, true, "ADMIN");
        User adminB = user(3L, true, "ADMIN");
        when(userRepository.findByIdWithRoles(2L)).thenReturn(Optional.of(adminA));
        when(userRepository.findByIdWithRoles(3L)).thenReturn(Optional.of(adminB));
        when(userRepository.countActiveAdmins()).thenReturn(2L, 1L);

        service.setActive(2L, false, actor);
        assertThrows(ConflictException.class, () -> service.setActive(3L, false, actor));
        verify(roleRepository, times(2)).findByRoleNameForUpdate("ADMIN");
    }

    @Test
    void listRolesSorted() {
        when(roleRepository.findAll()).thenReturn(List.of(role("USER"), role("ADMIN")));
        assertEquals(List.of("ADMIN", "USER"), service.listRoles());
    }
}
