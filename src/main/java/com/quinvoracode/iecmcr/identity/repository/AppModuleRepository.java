package com.quinvoracode.iecmcr.identity.repository;

import com.quinvoracode.iecmcr.identity.entity.AppModule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AppModuleRepository extends JpaRepository<AppModule, Long> {

    Optional<AppModule> findByCode(String code);

    List<AppModule> findByActiveTrueOrderByDisplayOrderAsc();

    List<AppModule> findByActiveTrueAndConfigurableTrueOrderByDisplayOrderAsc();
}
