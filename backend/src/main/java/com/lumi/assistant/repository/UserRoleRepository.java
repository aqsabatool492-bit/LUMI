package com.lumi.assistant.repository;

import com.lumi.assistant.entity.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * Repository for USER_ROLES — the single write path for role assignments.
 */
public interface UserRoleRepository extends JpaRepository<UserRole, Long> {

    @Query("""
            SELECT ur FROM UserRole ur
            JOIN FETCH ur.role
            WHERE ur.user.userId = :userId
            """)
    List<UserRole> findByUserId(@Param("userId") Long userId);

    boolean existsByUser_UserIdAndRole_RoleId(Long userId, Long roleId);

    long countByRole_RoleId(Long roleId);
}
