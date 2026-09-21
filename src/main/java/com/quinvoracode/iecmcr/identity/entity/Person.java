package com.quinvoracode.iecmcr.identity.entity;

import com.quinvoracode.iecmcr.identity.enums.DocumentType;
import com.quinvoracode.iecmcr.identity.enums.Gender;
import com.quinvoracode.iecmcr.shared.domain.AuditableEntity;
import com.quinvoracode.iecmcr.storage.entity.FileObject;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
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
@Table(name = "persons")
public class Person extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "document_type", nullable = false, length = 20)
    private DocumentType documentType;

    @Column(name = "document_number", nullable = false, length = 20)
    private String documentNumber;

    @Column(name = "first_name", nullable = false, length = 80)
    private String firstName;

    @Column(name = "paternal_surname", nullable = false, length = 80)
    private String paternalSurname;

    @Column(name = "maternal_surname", length = 80)
    private String maternalSurname;

    @Column(name = "birth_date")
    private LocalDate birthDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "gender", length = 20)
    private Gender gender;

    @Column(name = "phone", length = 25)
    private String phone;

    @Column(name = "email", length = 120)
    private String email;

    @Column(name = "address", length = 200)
    private String address;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "photo_file_id")
    private FileObject photoFile;

    public String getFullName() {
        StringBuilder builder = new StringBuilder(firstName).append(' ').append(paternalSurname);
        if (maternalSurname != null && !maternalSurname.isBlank()) {
            builder.append(' ').append(maternalSurname);
        }
        return builder.toString();
    }

    public String getListingName() {
        StringBuilder builder = new StringBuilder(paternalSurname);
        if (maternalSurname != null && !maternalSurname.isBlank()) {
            builder.append(' ').append(maternalSurname);
        }
        return builder.append(", ").append(firstName).toString();
    }
}
