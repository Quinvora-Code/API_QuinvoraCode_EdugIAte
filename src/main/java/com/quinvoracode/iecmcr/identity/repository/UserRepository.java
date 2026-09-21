package com.quinvoracode.iecmcr.identity.repository;

import com.quinvoracode.iecmcr.identity.entity.User;
import com.quinvoracode.iecmcr.identity.enums.RoleCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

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

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByUsernameIgnoreCaseAndIdNot(String username, Long id);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    List<User> findByRoleCode(RoleCode code);

    long countByRoleCode(RoleCode code);
}
