package com.quinvoracode.iecmcr.identity.repository;

import com.quinvoracode.iecmcr.identity.entity.RoleModulePermission;
import com.quinvoracode.iecmcr.identity.enums.RoleCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RoleModulePermissionRepository extends JpaRepository<RoleModulePermission, Long> {

    @Query("""
            SELECT p FROM RoleModulePermission p
            JOIN FETCH p.module m
            JOIN p.role r
            WHERE r.code = :roleCode AND m.active = TRUE
            ORDER BY m.displayOrder ASC
            """)
    List<RoleModulePermission> findActiveByRoleCode(RoleCode roleCode);

    @Query("""
            SELECT p FROM RoleModulePermission p
            JOIN FETCH p.module m
            WHERE p.role.id = :roleId
            ORDER BY m.displayOrder ASC
            """)
    List<RoleModulePermission> findByRoleId(Long roleId);

    Optional<RoleModulePermission> findByRoleIdAndModuleId(Long roleId, Long moduleId);
}
