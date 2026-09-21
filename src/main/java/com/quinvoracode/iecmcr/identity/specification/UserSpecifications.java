package com.quinvoracode.iecmcr.identity.specification;

import com.quinvoracode.iecmcr.identity.entity.Person;
import com.quinvoracode.iecmcr.identity.entity.User;
import com.quinvoracode.iecmcr.identity.enums.RoleCode;
import com.quinvoracode.iecmcr.identity.enums.UserStatus;
import jakarta.persistence.criteria.Join;
import org.springframework.data.jpa.domain.Specification;

public final class UserSpecifications {

    private UserSpecifications() {
    }

    public static Specification<User> withRole(RoleCode role) {
        return (root, query, builder) -> role == null ? null : builder.equal(root.get("role").get("code"), role);
    }

    public static Specification<User> withStatus(UserStatus status) {
        return (root, query, builder) -> status == null ? null : builder.equal(root.get("status"), status);
    }

    public static Specification<User> matching(String search) {
        return (root, query, builder) -> {
            if (search == null || search.isBlank()) {
                return null;
            }
            String pattern = "%" + search.trim().toLowerCase() + "%";
            Join<User, Person> person = root.join("person");
            return builder.or(
                    builder.like(builder.lower(root.get("username")), pattern),
                    builder.like(builder.lower(root.get("email")), pattern),
                    builder.like(builder.lower(person.get("firstName")), pattern),
                    builder.like(builder.lower(person.get("paternalSurname")), pattern),
                    builder.like(builder.lower(person.get("maternalSurname")), pattern),
                    builder.like(builder.lower(person.get("documentNumber")), pattern));
        };
    }
}
