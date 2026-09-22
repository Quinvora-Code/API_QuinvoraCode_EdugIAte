package com.quinvoracode.iecmcr.academic.repository;

import com.quinvoracode.iecmcr.academic.entity.Course;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CourseRepository extends JpaRepository<Course, Long> {

    Optional<Course> findByCode(String code);

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);

    List<Course> findByActiveTrueOrderByNameAsc();

    long countByActiveTrue();

    @Query("""
            SELECT c FROM Course c
            WHERE (LOWER(c.name) LIKE :pattern OR LOWER(c.code) LIKE :pattern)
              AND (:active IS NULL OR c.active = :active)
            """)
    Page<Course> search(String pattern, Boolean active, Pageable pageable);
}
