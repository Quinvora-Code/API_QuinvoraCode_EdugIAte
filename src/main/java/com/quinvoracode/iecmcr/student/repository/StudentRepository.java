package com.quinvoracode.iecmcr.student.repository;

import com.quinvoracode.iecmcr.student.entity.Student;
import com.quinvoracode.iecmcr.student.enums.StudentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface StudentRepository extends JpaRepository<Student, Long>, JpaSpecificationExecutor<Student> {

    Optional<Student> findByPersonId(Long personId);

    @Query("SELECT s.id FROM Student s WHERE s.person.id = :personId")
    Optional<Long> findIdByPersonId(Long personId);

    Optional<Student> findByStudentCode(String studentCode);

    boolean existsByStudentCode(String studentCode);

    long countByStatus(StudentStatus status);

    @Query("SELECT MAX(s.studentCode) FROM Student s WHERE s.studentCode LIKE CONCAT(:prefix, '%')")
    Optional<String> findMaxCodeByPrefix(String prefix);
}
