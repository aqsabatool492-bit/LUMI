package com.lumi.assistant.security;

import com.lumi.assistant.entity.Role;
import com.lumi.assistant.entity.User;
import com.lumi.assistant.entity.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;

import static org.junit.jupiter.api.Assertions.*;

/** Unit tests for UserPrincipal role mapping — no database. */
class UserPrincipalTest {

    private static UserRole role(String name) {
        Role r = new Role();
        r.setRoleName(name);
        UserRole ur = new UserRole();
        ur.setRole(r);
        return ur;
    }

    @Test
    void mapsRolesToRolePrefixedAuthorities() {
        User u = new User();
        u.setUserId(7L);
        u.setEmail("admin@lumi.local");
        u.setPasswordHash("hash");
        u.setActive(true);
        u.addRole(role("ADMIN"));
        u.addRole(role("USER"));

        UserPrincipal p = UserPrincipal.from(u);

        assertEquals(7L, p.getUserId());
        assertEquals("admin@lumi.local", p.getUsername());
        assertTrue(p.isEnabled());
        var names = p.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
        assertTrue(names.contains("ROLE_ADMIN"));
        assertTrue(names.contains("ROLE_USER"));
        assertEquals(2, names.size());
    }

    @Test
    void inactiveUserIsDisabled() {
        User u = new User();
        u.setUserId(8L);
        u.setEmail("x@lumi.local");
        u.setPasswordHash("hash");
        u.setActive(false);
        u.addRole(role("USER"));

        assertFalse(UserPrincipal.from(u).isEnabled());
    }

    @Test
    void addRoleSynchronizesBothSides() {
        User u = new User();
        u.setUserId(9L);
        UserRole ur = role("USER");

        u.addRole(ur);

        assertSame(u, ur.getUser());
        assertEquals(1, u.getUserRoles().size());
        assertTrue(u.getUserRoles().contains(ur));
    }

    @Test
    void addRoleRejectsDuplicateAssignment() {
        User u = new User();
        u.setUserId(10L);
        u.addRole(role("USER"));

        assertThrows(IllegalStateException.class, () -> u.addRole(role("USER")));
        assertEquals(1, u.getUserRoles().size());
    }

    @Test
    void userRoleIsNotTheOwningSideOfCascadeToRole() {
        UserRole ur = role("ADMIN");
        // Removing the assignment must not touch the Role object.
        User u = new User();
        u.setUserId(11L);
        u.addRole(ur);
        Role r = ur.getRole();
        u.removeRole(ur);

        assertSame(r, ur.getRole());
        assertEquals("ADMIN", r.getRoleName());
        assertTrue(u.getUserRoles().isEmpty());
    }

    @Test
    void systemRolesAreProtectedFromDeletion() {
        Role admin = new Role();
        admin.setRoleName(Role.ROLE_ADMIN);
        assertTrue(admin.isSystemRole());

        Role custom = new Role();
        custom.setRoleName("REVIEWER");
        assertFalse(custom.isSystemRole());
    }
}
