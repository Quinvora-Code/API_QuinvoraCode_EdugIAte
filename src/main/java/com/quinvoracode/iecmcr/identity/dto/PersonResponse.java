package com.quinvoracode.iecmcr.identity.dto;

import com.quinvoracode.iecmcr.identity.enums.DocumentType;
import com.quinvoracode.iecmcr.identity.enums.Gender;

import java.time.LocalDate;

public record PersonResponse(
        Long id,
        DocumentType documentType,
        String documentNumber,
        String firstName,
        String paternalSurname,
        String maternalSurname,
        String fullName,
        String listingName,
        LocalDate birthDate,
        Gender gender,
        String phone,
        String email,
        String address,
        String photoUrl
) {
}
