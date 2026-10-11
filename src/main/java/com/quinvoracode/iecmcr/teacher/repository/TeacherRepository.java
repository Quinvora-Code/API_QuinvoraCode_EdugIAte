package com.quinvoracode.iecmcr.teacher.repository;

import com.quinvoracode.iecmcr.teacher.entity.Teacher;
import com.quinvoracode.iecmcr.teacher.enums.TeacherStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TeacherRepository extends JpaRepository<Teacher, Long>, JpaSpecificationExecutor<Teacher> {

    Optional<Teacher> findByPersonId(Long personId);

    @Query("SELECT t.id FROM Teacher t WHERE t.person.id = :personId")
    Optional<Long> findIdByPersonId(Long personId);

    Optional<Teacher> findByTeacherCode(String teacherCode);

    boolean existsByTeacherCode(String teacherCode);

    long countByStatus(TeacherStatus status);

    @Query("SELECT MAX(t.teacherCode) FROM Teacher t WHERE t.teacherCode LIKE CONCAT(:prefix, '%')")
    Optional<String> findMaxCodeByPrefix(String prefix);
}
