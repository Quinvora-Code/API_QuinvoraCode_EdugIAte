package com.quinvoracode.iecmcr.student.entity;

import com.quinvoracode.iecmcr.identity.entity.Person;
import com.quinvoracode.iecmcr.shared.domain.AuditableEntity;
import com.quinvoracode.iecmcr.student.enums.StudentStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "students")
public class Student extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "person_id", nullable = false, unique = true)
    private Person person;

    @Column(name = "student_code", nullable = false, length = 20, unique = true)
    private String studentCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private StudentStatus status;

    @Column(name = "admission_date")
    private LocalDate admissionDate;

    @Column(name = "guardian_name", length = 160)
    private String guardianName;

    @Column(name = "guardian_phone", length = 25)
    private String guardianPhone;

    @Column(name = "guardian_email", length = 120)
    private String guardianEmail;

    @Column(name = "guardian_relationship", length = 40)
    private String guardianRelationship;

    @Column(name = "observations", length = 500)
    private String observations;
}
