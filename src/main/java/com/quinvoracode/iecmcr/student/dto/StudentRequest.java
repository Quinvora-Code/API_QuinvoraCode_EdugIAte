package com.quinvoracode.iecmcr.student.dto;

import com.quinvoracode.iecmcr.identity.dto.PersonRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record StudentRequest(
        @NotNull(message = "Los datos personales son obligatorios")
        @Valid
        PersonRequest person,

        LocalDate admissionDate,

        @Size(max = 160)
        String guardianName,

        @Pattern(regexp = "^$|^[0-9+()\\-\\s]{6,25}$", message = "El telefono del apoderado no es valido")
        String guardianPhone,

        @Email(message = "El correo del apoderado no es valido")
        @Size(max = 120)
        String guardianEmail,

        @Size(max = 40)
        String guardianRelationship,

        @Size(max = 500)
        String observations,

        Long sectionId,

        Boolean createCredentials
) {
}
