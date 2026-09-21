package com.quinvoracode.iecmcr.student.specification;

import com.quinvoracode.iecmcr.enrollment.entity.Enrollment;
import com.quinvoracode.iecmcr.identity.entity.Person;
import com.quinvoracode.iecmcr.student.entity.Student;
import com.quinvoracode.iecmcr.student.enums.StudentStatus;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

public final class StudentSpecifications {

    private StudentSpecifications() {
    }

    public static Specification<Student> withStatus(StudentStatus status) {
        return (root, query, builder) -> status == null ? null : builder.equal(root.get("status"), status);
    }

    public static Specification<Student> matching(String search) {
        return (root, query, builder) -> {
            if (search == null || search.isBlank()) {
                return null;
            }
            String pattern = "%" + search.trim().toLowerCase() + "%";
            Join<Student, Person> person = root.join("person");
            return builder.or(
                    builder.like(builder.lower(root.get("studentCode")), pattern),
                    builder.like(builder.lower(person.get("documentNumber")), pattern),
                    builder.like(builder.lower(person.get("firstName")), pattern),
                    builder.like(builder.lower(person.get("paternalSurname")), pattern),
                    builder.like(builder.lower(person.get("maternalSurname")), pattern));
        };
    }

    public static Specification<Student> enrolledInSection(Long sectionId) {
        return (root, query, builder) -> {
            if (sectionId == null) {
                return null;
            }
            Subquery<Long> subquery = query.subquery(Long.class);
            var enrollment = subquery.from(Enrollment.class);
            subquery.select(enrollment.get("student").get("id"))
                    .where(builder.and(
                            builder.equal(enrollment.get("section").get("id"), sectionId),
                            builder.equal(enrollment.get("status"), com.quinvoracode.iecmcr.enrollment.enums.EnrollmentStatus.ACTIVE)));
            return root.get("id").in(subquery);
        };
    }

    public static Specification<Student> enrolledInGrade(Long gradeId, Long academicYearId) {
        return (root, query, builder) -> {
            if (gradeId == null || academicYearId == null) {
                return null;
            }
            Subquery<Long> subquery = query.subquery(Long.class);
            var enrollment = subquery.from(Enrollment.class);
            subquery.select(enrollment.get("student").get("id"))
                    .where(builder.and(
                            builder.equal(enrollment.get("section").get("grade").get("id"), gradeId),
                            builder.equal(enrollment.get("academicYear").get("id"), academicYearId),
                            builder.equal(enrollment.get("status"), com.quinvoracode.iecmcr.enrollment.enums.EnrollmentStatus.ACTIVE)));
            return root.get("id").in(subquery);
        };
    }
}
