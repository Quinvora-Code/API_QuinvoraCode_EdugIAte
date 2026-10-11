package com.quinvoracode.iecmcr.identity.repository;

import com.quinvoracode.iecmcr.identity.entity.User;
import com.quinvoracode.iecmcr.identity.enums.RoleCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {

    @Query("""
            SELECT u FROM User u
            JOIN FETCH u.role
            JOIN FETCH u.person
            WHERE LOWER(u.username) = LOWER(:identifier) OR LOWER(u.email) = LOWER(:identifier)
            """)
    Optional<User> findByUsernameOrEmail(String identifier);

    @Query("""
            SELECT u FROM User u
            JOIN FETCH u.role
            JOIN FETCH u.person
            WHERE u.id = :id
            """)
    Optional<User> findDetailedById(Long id);

    Optional<User> findByPersonId(Long personId);

    List<User> findByPersonIdIn(Collection<Long> personIds);

    @Query("SELECT u.id FROM User u WHERE u.person.id = :personId")
    Optional<Long> findIdByPersonId(Long personId);

    @Modifying
    @Query("UPDATE User u SET u.failedAttempts = u.failedAttempts + 1 WHERE u.id = :userId")
    int incrementFailedAttempts(Long userId);

    @Query("SELECT u.failedAttempts FROM User u WHERE u.id = :userId")
    Optional<Integer> findFailedAttempts(Long userId);

    @Modifying
    @Query("UPDATE User u SET u.failedAttempts = 0, u.lockedUntil = :until WHERE u.id = :userId")
    int lockUntil(Long userId, OffsetDateTime until);

    /**
     * Registra un inicio de sesion exitoso sin control de version: dos inicios simultaneos de la misma
     * cuenta (doble clic, dos dispositivos) ya no chocan. Devuelve 0 si la cuenta no esta habilitada.
     */
    @Modifying
    @Query("""
            UPDATE User u SET u.failedAttempts = 0, u.lockedUntil = NULL, u.lastLoginAt = :moment
            WHERE u.id = :userId
              AND u.status = com.quinvoracode.iecmcr.identity.enums.UserStatus.ACTIVE
              AND (u.lockedUntil IS NULL OR u.lockedUntil <= :moment)
            """)
    int recordSuccessfulLogin(Long userId, OffsetDateTime moment);

    @Modifying
    @Query("UPDATE User u SET u.passwordHash = :newHash WHERE u.id = :userId AND u.passwordHash = :currentHash")
    int replacePasswordHash(Long userId, String currentHash, String newHash);

    /** Usuarios de los alumnos con matricula activa en un salon. */
    @Query("""
            SELECT u.id FROM User u, Enrollment e
            WHERE u.person.id = e.student.person.id
              AND e.section.id = :sectionId
              AND e.status = com.quinvoracode.iecmcr.enrollment.enums.EnrollmentStatus.ACTIVE
            """)
    List<Long> findActiveStudentUserIdsBySection(Long sectionId);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByUsernameIgnoreCaseAndIdNot(String username, Long id);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    List<User> findByRoleCode(RoleCode code);

    long countByRoleCode(RoleCode code);
}
