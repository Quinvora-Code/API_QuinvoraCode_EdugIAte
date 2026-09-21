package com.quinvoracode.iecmcr.identity.dto;

import com.quinvoracode.iecmcr.identity.enums.DocumentType;
import com.quinvoracode.iecmcr.identity.enums.Gender;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record PersonRequest(
        @NotNull(message = "El tipo de documento es obligatorio")
        DocumentType documentType,

        @NotBlank(message = "El numero de documento es obligatorio")
        @Pattern(regexp = "^[A-Za-z0-9]{6,20}$", message = "El numero de documento no tiene un formato valido")
        String documentNumber,

        @NotBlank(message = "Los nombres son obligatorios")
        @Size(max = 80)
        String firstName,

        @NotBlank(message = "El apellido paterno es obligatorio")
        @Size(max = 80)
        String paternalSurname,

        @Size(max = 80)
        String maternalSurname,

        @Past(message = "La fecha de nacimiento debe ser anterior a hoy")
        LocalDate birthDate,

        Gender gender,

        @Pattern(regexp = "^$|^[0-9+()\\-\\s]{6,25}$", message = "El telefono no tiene un formato valido")
        String phone,

        @Email(message = "El correo no tiene un formato valido")
        @Size(max = 120)
        String email,

        @Size(max = 200)
        String address
) {
}
