package com.quinvoracode.iecmcr.teacher.specification;

import com.quinvoracode.iecmcr.identity.entity.Person;
import com.quinvoracode.iecmcr.teacher.entity.Teacher;
import com.quinvoracode.iecmcr.teacher.enums.TeacherStatus;
import jakarta.persistence.criteria.Join;
import org.springframework.data.jpa.domain.Specification;

public final class TeacherSpecifications {

    private TeacherSpecifications() {
    }

    public static Specification<Teacher> withStatus(TeacherStatus status) {
        return (root, query, builder) -> status == null ? null : builder.equal(root.get("status"), status);
    }

    public static Specification<Teacher> matching(String search) {
        return (root, query, builder) -> {
            if (search == null || search.isBlank()) {
                return null;
            }
            String pattern = "%" + search.trim().toLowerCase() + "%";
            Join<Teacher, Person> person = root.join("person");
            return builder.or(
                    builder.like(builder.lower(root.get("teacherCode")), pattern),
                    builder.like(builder.lower(root.get("specialty")), pattern),
                    builder.like(builder.lower(person.get("documentNumber")), pattern),
                    builder.like(builder.lower(person.get("firstName")), pattern),
                    builder.like(builder.lower(person.get("paternalSurname")), pattern),
                    builder.like(builder.lower(person.get("maternalSurname")), pattern));
        };
    }
}
