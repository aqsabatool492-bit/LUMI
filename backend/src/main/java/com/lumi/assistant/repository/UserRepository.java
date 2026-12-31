package com.lumi.assistant.repository;

import com.lumi.assistant.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    /**
     * Loads the user row with a pessimistic write lock (SELECT ... FOR UPDATE).
     * Used to serialize password-reset token issuance for one account across
     * all backend instances: the second concurrent request blocks on this row
     * until the first transaction commits, then invalidates the first token
     * before inserting its own.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM User u WHERE u.email = :email")
    Optional<User> findByEmailForUpdate(@Param("email") String email);

    /** Loads the user with USER_ROLES + ROLE in one query (for authentication). */
    @Query("""
            SELECT DISTINCT u FROM User u
            LEFT JOIN FETCH u.userRoles ur
            LEFT JOIN FETCH ur.role
            WHERE u.email = :email
            """)
    Optional<User> findByEmailWithRoles(@Param("email") String email);

    /** Loads the user with USER_ROLES + ROLE in one query (for JWT authentication). */
    @Query("""
            SELECT DISTINCT u FROM User u
            LEFT JOIN FETCH u.userRoles ur
            LEFT JOIN FETCH ur.role
            WHERE u.userId = :userId
            """)
    Optional<User> findByIdWithRoles(@Param("userId") Long userId);

    boolean existsByEmail(String email);

    long countByActiveTrue();

    long countByCreatedAtBetween(LocalDateTime from, LocalDateTime to);

    @Query("""
            SELECT u FROM User u
            WHERE (:q IS NULL OR LOCATE(LOWER(:q), LOWER(u.fullName)) > 0
                              OR LOCATE(LOWER(:q), LOWER(u.email)) > 0)
              AND (:active IS NULL OR u.active = :active)
            """)
    Page<User> search(@Param("q") String q, @Param("active") Boolean active, Pageable pageable);

    /** Number of active users holding the ADMIN role (last-admin protection). */
    @Query("""
            SELECT COUNT(DISTINCT u) FROM User u
            JOIN u.userRoles ur
            JOIN ur.role r
            WHERE r.roleName = 'ADMIN' AND u.active = true
            """)
    long countActiveAdmins();
}
