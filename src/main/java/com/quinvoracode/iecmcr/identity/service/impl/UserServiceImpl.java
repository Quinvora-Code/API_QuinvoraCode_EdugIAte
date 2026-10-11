package com.quinvoracode.iecmcr.identity.service.impl;

import com.quinvoracode.iecmcr.audit.service.AuditService;
import com.quinvoracode.iecmcr.auth.repository.RefreshTokenRepository;
import com.quinvoracode.iecmcr.config.AppProperties;
import com.quinvoracode.iecmcr.identity.dto.ResetPasswordRequest;
import com.quinvoracode.iecmcr.identity.dto.UserCreateRequest;
import com.quinvoracode.iecmcr.identity.dto.UserResponse;
import com.quinvoracode.iecmcr.identity.dto.UserUpdateRequest;
import com.quinvoracode.iecmcr.identity.entity.Person;
import com.quinvoracode.iecmcr.identity.entity.Role;
import com.quinvoracode.iecmcr.identity.entity.User;
import com.quinvoracode.iecmcr.identity.enums.RoleCode;
import com.quinvoracode.iecmcr.identity.enums.UserStatus;
import com.quinvoracode.iecmcr.identity.mapper.UserMapper;
import com.quinvoracode.iecmcr.identity.repository.PersonRepository;
import com.quinvoracode.iecmcr.identity.repository.RoleRepository;
import com.quinvoracode.iecmcr.identity.repository.UserRepository;
import com.quinvoracode.iecmcr.identity.service.UserService;
import com.quinvoracode.iecmcr.identity.specification.UserSpecifications;
import com.quinvoracode.iecmcr.security.core.SecurityUtils;
import com.quinvoracode.iecmcr.security.core.UserPrincipalService;
import com.quinvoracode.iecmcr.shared.dto.PageResponse;
import com.quinvoracode.iecmcr.shared.exception.BusinessException;
import com.quinvoracode.iecmcr.shared.exception.ConflictException;
import com.quinvoracode.iecmcr.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.time.OffsetDateTime;
import java.util.Locale;
import com.quinvoracode.iecmcr.config.CacheConfig;
import org.springframework.cache.annotation.CacheEvict;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PersonRepository personRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final UserPrincipalService userPrincipalService;
    private final AuditService auditService;
    private final AppProperties appProperties;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<UserResponse> search(String search, RoleCode role, UserStatus status, Pageable pageable) {
        Specification<User> specification = Specification.allOf(
                UserSpecifications.matching(search),
                UserSpecifications.withRole(role),
                UserSpecifications.withStatus(status));
        return PageResponse.from(userRepository.findAll(specification, pageable), userMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse get(Long userId) {
        return userMapper.toResponse(requireUser(userId));
    }

    @Override
    @Transactional
    public UserResponse create(UserCreateRequest request) {
        Person person = personRepository.findById(request.personId())
                .orElseThrow(() -> ResourceNotFoundException.of("Persona", request.personId()));
        if (userRepository.findByPersonId(person.getId()).isPresent()) {
            throw new ConflictException("La persona ya cuenta con un usuario asignado");
        }
        String password = request.password() == null || request.password().isBlank()
                ? appProperties.security().defaultPassword()
                : request.password();
        User user = provisionAccount(person, request.role(), request.username(), password);
        user.setEmail(normalizeEmail(request.email()));
        validateEmail(user.getEmail(), null);

        auditService.record("USER_CREATED", "User", user.getId(), "Se creo el usuario " + user.getUsername());
        return userMapper.toResponse(user);
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheConfig.ANNOUNCEMENT_AUDIENCE, key = "#userId")
    public UserResponse update(Long userId, UserUpdateRequest request) {
        User user = requireUser(userId);
        String username = request.username().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByUsernameIgnoreCaseAndIdNot(username, userId)) {
            throw new ConflictException("El nombre de usuario ya esta en uso");
        }
        String email = normalizeEmail(request.email());
        validateEmail(email, userId);

        if (user.getRole().getCode() == RoleCode.DIRECTOR && request.role() != RoleCode.DIRECTOR
                && userRepository.countByRoleCode(RoleCode.DIRECTOR) <= 1) {
            throw new BusinessException("Debe existir al menos un usuario con rol director");
        }
        if (user.getId().equals(SecurityUtils.currentUserIdOrNull()) && request.status() != UserStatus.ACTIVE) {
            throw new BusinessException("No puede desactivar su propio usuario");
        }

        user.setUsername(username);
        user.setEmail(email);
        user.setRole(requireRole(request.role()));
        user.setStatus(request.status());
        if (request.status() != UserStatus.LOCKED) {
            user.setLockedUntil(null);
            user.setFailedAttempts(0);
        }

        userPrincipalService.evict(userId);
        auditService.record("USER_UPDATED", "User", userId, "Se actualizo el usuario " + username);
        return userMapper.toResponse(user);
    }

    @Override
    @Transactional
    public String resetPassword(Long userId, ResetPasswordRequest request) {
        User user = requireUser(userId);
        String password = request.newPassword() == null || request.newPassword().isBlank()
                ? appProperties.security().defaultPassword()
                : request.newPassword();

        user.setPasswordHash(passwordEncoder.encode(password));
        user.setMustChangePassword(request.forceChangeOnNextLogin());
        user.setPasswordChangedAt(OffsetDateTime.now());
        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        if (user.getStatus() == UserStatus.LOCKED) {
            user.setStatus(UserStatus.ACTIVE);
        }

        refreshTokenRepository.revokeAllForUser(userId, OffsetDateTime.now());
        userPrincipalService.evict(userId);
        auditService.record("USER_PASSWORD_RESET", "User", userId,
                "Se restablecio la contrasenia de " + user.getUsername());
        return password;
    }

    @Override
    @Transactional
    public UserResponse changeStatus(Long userId, UserStatus status) {
        User user = requireUser(userId);
        if (user.getId().equals(SecurityUtils.currentUserIdOrNull()) && status != UserStatus.ACTIVE) {
            throw new BusinessException("No puede desactivar su propio usuario");
        }
        if (user.getRole().getCode() == RoleCode.DIRECTOR && status != UserStatus.ACTIVE
                && userRepository.countByRoleCode(RoleCode.DIRECTOR) <= 1) {
            throw new BusinessException("Debe existir al menos un director activo");
        }
        user.setStatus(status);
        if (status != UserStatus.ACTIVE) {
            refreshTokenRepository.revokeAllForUser(userId, OffsetDateTime.now());
        } else {
            user.setLockedUntil(null);
            user.setFailedAttempts(0);
        }
        userPrincipalService.evict(userId);
        auditService.record("USER_STATUS_CHANGED", "User", userId, "Nuevo estado: " + status);
        return userMapper.toResponse(user);
    }

    @Override
    @Transactional
    public UserResponse unlock(Long userId) {
        User user = requireUser(userId);
        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        if (user.getStatus() == UserStatus.LOCKED) {
            user.setStatus(UserStatus.ACTIVE);
        }
        userPrincipalService.evict(userId);
        auditService.record("USER_UNLOCKED", "User", userId, "Se desbloqueo el usuario " + user.getUsername());
        return userMapper.toResponse(user);
    }

    @Override
    @Transactional
    public User provisionAccount(Person person, RoleCode roleCode, String username, String rawPassword) {
        String finalUsername = username == null || username.isBlank()
                ? buildUsername(person, null)
                : username.trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByUsernameIgnoreCase(finalUsername)) {
            throw new ConflictException("El nombre de usuario " + finalUsername + " ya esta en uso");
        }
        User user = User.builder()
                .username(finalUsername)
                .passwordHash(passwordEncoder.encode(rawPassword))
                .person(person)
                .role(requireRole(roleCode))
                .status(UserStatus.ACTIVE)
                .mustChangePassword(true)
                .failedAttempts(0)
                .passwordChangedAt(OffsetDateTime.now())
                .build();
        return userRepository.save(user);
    }

    @Override
    public String buildUsername(Person person, String suffix) {
        String base = (initial(person.getFirstName()) + stripAccents(person.getPaternalSurname()))
                .replaceAll("[^a-z0-9]", "");
        if (base.length() < 4) {
            base = (base + stripAccents(person.getMaternalSurname() == null ? "" : person.getMaternalSurname()))
                    .replaceAll("[^a-z0-9]", "");
        }
        String candidate = suffix == null || suffix.isBlank() ? base : base + suffix;
        String unique = candidate;
        int counter = 1;
        while (userRepository.existsByUsernameIgnoreCase(unique)) {
            unique = candidate + counter++;
        }
        return unique;
    }

    private String initial(String value) {
        return value == null || value.isBlank() ? "" : stripAccents(value.substring(0, 1));
    }

    private String stripAccents(String value) {
        return Normalizer.normalize(value == null ? "" : value, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .toLowerCase(Locale.ROOT)
                .trim();
    }

    private String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private void validateEmail(String email, Long userId) {
        if (email == null) {
            return;
        }
        boolean exists = userId == null
                ? userRepository.existsByEmailIgnoreCase(email)
                : userRepository.existsByEmailIgnoreCaseAndIdNot(email, userId);
        if (exists) {
            throw new ConflictException("El correo ya esta registrado en otro usuario");
        }
    }

    private User requireUser(Long userId) {
        return userRepository.findDetailedById(userId)
                .orElseThrow(() -> ResourceNotFoundException.of("Usuario", userId));
    }

    private Role requireRole(RoleCode roleCode) {
        return roleRepository.findByCode(roleCode)
                .orElseThrow(() -> ResourceNotFoundException.of("Rol", roleCode));
    }
}
