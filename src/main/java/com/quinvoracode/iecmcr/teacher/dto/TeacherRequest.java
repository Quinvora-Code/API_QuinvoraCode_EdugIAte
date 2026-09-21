package com.quinvoracode.iecmcr.teacher.dto;

import com.quinvoracode.iecmcr.identity.dto.PersonRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record TeacherRequest(
        @NotNull(message = "Los datos personales son obligatorios")
        @Valid
        PersonRequest person,

        @Size(max = 120)
        String specialty,

        LocalDate hireDate,

        Boolean createCredentials
) {
}
