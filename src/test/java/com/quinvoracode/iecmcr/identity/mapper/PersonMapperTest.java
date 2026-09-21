package com.quinvoracode.iecmcr.identity.mapper;

import com.quinvoracode.iecmcr.identity.dto.PersonRequest;
import com.quinvoracode.iecmcr.identity.entity.Person;
import com.quinvoracode.iecmcr.identity.enums.DocumentType;
import com.quinvoracode.iecmcr.identity.enums.Gender;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class PersonMapperTest {

    private final PersonMapper mapper = new PersonMapper();

    @Test
    @DisplayName("Normaliza espacios, documento en mayusculas y campos vacios como nulos")
    void normalizesIncomingData() {
        PersonRequest request = new PersonRequest(
                DocumentType.DNI, " 7412a589 ", "  Ana   Lucia ", " Torres ", " Lopez ",
                LocalDate.of(2010, 4, 5), Gender.FEMENINO, "  ", "", "   ");

        Person person = mapper.toEntity(request);

        assertThat(person.getDocumentNumber()).isEqualTo("7412A589");
        assertThat(person.getFirstName()).isEqualTo("Ana Lucia");
        assertThat(person.getPaternalSurname()).isEqualTo("Torres");
        assertThat(person.getPhone()).isNull();
        assertThat(person.getEmail()).isNull();
        assertThat(person.getAddress()).isNull();
    }

    @Test
    @DisplayName("Construye el nombre completo y el nombre para listados")
    void buildsDisplayNames() {
        Person person = mapper.toEntity(new PersonRequest(
                DocumentType.DNI, "70123456", "Ana", "Torres", "Lopez",
                null, null, null, null, null));

        assertThat(person.getFullName()).isEqualTo("Ana Torres Lopez");
        assertThat(person.getListingName()).isEqualTo("Torres Lopez, Ana");
    }

    @Test
    @DisplayName("Omite el apellido materno cuando no fue informado")
    void handlesMissingMaternalSurname() {
        Person person = mapper.toEntity(new PersonRequest(
                DocumentType.CARNET_EXTRANJERIA, "CE998877", "Bruno", "Salas", null,
                null, null, null, null, null));

        assertThat(person.getFullName()).isEqualTo("Bruno Salas");
        assertThat(person.getListingName()).isEqualTo("Salas, Bruno");
    }
}
