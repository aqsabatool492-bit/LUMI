package com.lumi.assistant.repository;

import com.lumi.assistant.entity.Role;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {
    Optional<Role> findByRoleName(String roleName);
    boolean existsByRoleName(String roleName);

    /**
     * Loads the role row with a pessimistic write lock (SELECT ... FOR UPDATE).
     * Locking the ADMIN role row serializes every admin-affecting mutation
     * (deactivation, role assignment/removal) across all backend instances, so
     * two concurrent requests cannot both observe "more than one active admin"
     * and together remove the last one.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Role r WHERE r.roleName = :roleName")
    Optional<Role> findByRoleNameForUpdate(@Param("roleName") String roleName);
}
