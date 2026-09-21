package com.quinvoracode.iecmcr.bootstrap;

import com.quinvoracode.iecmcr.config.AppProperties;
import com.quinvoracode.iecmcr.identity.entity.Person;
import com.quinvoracode.iecmcr.identity.entity.User;
import com.quinvoracode.iecmcr.identity.enums.DocumentType;
import com.quinvoracode.iecmcr.identity.enums.RoleCode;
import com.quinvoracode.iecmcr.identity.enums.UserStatus;
import com.quinvoracode.iecmcr.identity.repository.PersonRepository;
import com.quinvoracode.iecmcr.identity.repository.RoleRepository;
import com.quinvoracode.iecmcr.identity.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

@Slf4j
@Order(1)
@Component
@RequiredArgsConstructor
public class DirectorBootstrapRunner implements ApplicationRunner {

    private static final String DEFAULT_USERNAME = "director";
    private static final String DEFAULT_DOCUMENT = "00000001";

    private final UserRepository userRepository;
    private final PersonRepository personRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties appProperties;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.countByRoleCode(RoleCode.DIRECTOR) > 0) {
            return;
        }

        Person person = personRepository
                .findByDocumentTypeAndDocumentNumber(DocumentType.DNI, DEFAULT_DOCUMENT)
                .orElseGet(() -> personRepository.save(Person.builder()
                        .documentType(DocumentType.DNI)
                        .documentNumber(DEFAULT_DOCUMENT)
                        .firstName("Direccion")
                        .paternalSurname("General")
                        .email("direccion@iecmcr.edu.pe")
                        .build()));

        userRepository.save(User.builder()
                .username(DEFAULT_USERNAME)
                .email(person.getEmail())
                .passwordHash(passwordEncoder.encode(appProperties.security().defaultPassword()))
                .person(person)
                .role(roleRepository.findByCode(RoleCode.DIRECTOR).orElseThrow())
                .status(UserStatus.ACTIVE)
                .mustChangePassword(true)
                .failedAttempts(0)
                .passwordChangedAt(OffsetDateTime.now())
                .build());

        log.warn("Se creo el usuario inicial '{}' con la contrasenia configurada en app.security.default-password. "
                + "Cambiela en el primer inicio de sesion.", DEFAULT_USERNAME);
    }
}
