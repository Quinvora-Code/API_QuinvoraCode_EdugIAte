package com.quinvoracode.iecmcr.identity.repository;

import com.quinvoracode.iecmcr.identity.entity.Role;
import com.quinvoracode.iecmcr.identity.enums.RoleCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RoleRepository extends JpaRepository<Role, Long> {

    Optional<Role> findByCode(RoleCode code);
}
