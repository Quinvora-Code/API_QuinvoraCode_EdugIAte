package com.quinvoracode.iecmcr.identity.mapper;

import com.quinvoracode.iecmcr.identity.dto.PersonRequest;
import com.quinvoracode.iecmcr.identity.dto.PersonResponse;
import com.quinvoracode.iecmcr.identity.entity.Person;
import org.springframework.stereotype.Component;

@Component
public class PersonMapper {

    public PersonResponse toResponse(Person person) {
        if (person == null) {
            return null;
        }
        return new PersonResponse(
                person.getId(),
                person.getDocumentType(),
                person.getDocumentNumber(),
                person.getFirstName(),
                person.getPaternalSurname(),
                person.getMaternalSurname(),
                person.getFullName(),
                person.getListingName(),
                person.getBirthDate(),
                person.getGender(),
                person.getPhone(),
                person.getEmail(),
                person.getAddress(),
                person.getPhotoFile() == null ? null : "/files/" + person.getPhotoFile().getId() + "/download");
    }

    public Person toEntity(PersonRequest request) {
        Person person = new Person();
        apply(request, person);
        return person;
    }

    public void apply(PersonRequest request, Person person) {
        person.setDocumentType(request.documentType());
        person.setDocumentNumber(request.documentNumber().trim().toUpperCase());
        person.setFirstName(normalize(request.firstName()));
        person.setPaternalSurname(normalize(request.paternalSurname()));
        person.setMaternalSurname(normalize(request.maternalSurname()));
        person.setBirthDate(request.birthDate());
        person.setGender(request.gender());
        person.setPhone(blankToNull(request.phone()));
        person.setEmail(blankToNull(request.email()));
        person.setAddress(blankToNull(request.address()));
    }

    private String normalize(String value) {
        return value == null ? null : value.trim().replaceAll("\\s+", " ");
    }

    private String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
