package com.quinvoracode.iecmcr.auth.service.impl;

import com.quinvoracode.iecmcr.audit.service.AuditService;
import com.quinvoracode.iecmcr.auth.dto.AuthenticatedUserResponse;
import com.quinvoracode.iecmcr.auth.dto.ChangePasswordRequest;
import com.quinvoracode.iecmcr.auth.dto.LoginRequest;
import com.quinvoracode.iecmcr.auth.dto.TokenResponse;
import com.quinvoracode.iecmcr.auth.entity.RefreshToken;
import com.quinvoracode.iecmcr.auth.repository.RefreshTokenRepository;
import com.quinvoracode.iecmcr.auth.service.AuthService;
import com.quinvoracode.iecmcr.config.AppProperties;
import com.quinvoracode.iecmcr.identity.entity.User;
import com.quinvoracode.iecmcr.identity.enums.UserStatus;
import com.quinvoracode.iecmcr.identity.repository.UserRepository;
import com.quinvoracode.iecmcr.identity.service.RoleAccessService;
import com.quinvoracode.iecmcr.security.core.AppUserDetails;
import com.quinvoracode.iecmcr.security.core.UserPrincipalService;
import com.quinvoracode.iecmcr.security.jwt.JwtService;
import com.quinvoracode.iecmcr.shared.exception.ApiException;
import com.quinvoracode.iecmcr.shared.exception.BusinessException;
import com.quinvoracode.iecmcr.shared.exception.ErrorCode;
import com.quinvoracode.iecmcr.shared.exception.ResourceNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.HexFormat;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final String TOKEN_TYPE = "Bearer";
    private static final int REFRESH_TOKEN_BYTES = 48;

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final UserPrincipalService userPrincipalService;
    private final RoleAccessService roleAccessService;
    private final AuditService auditService;
    private final AppProperties appProperties;
    private final SecureRandom secureRandom = new SecureRandom();

    @Override
    @Transactional
    public TokenResponse login(LoginRequest request, HttpServletRequest httpRequest) {
        User user = userRepository.findByUsernameOrEmail(request.username().trim())
                .orElseThrow(() -> new ApiException(ErrorCode.INVALID_CREDENTIALS, "Usuario o contrasenia incorrectos"));

        assertAccountUsable(user);

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            registerFailedAttempt(user);
            throw new ApiException(ErrorCode.INVALID_CREDENTIALS, "Usuario o contrasenia incorrectos");
        }

        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        user.setLastLoginAt(OffsetDateTime.now());
        userPrincipalService.evict(user.getId());

        AppUserDetails principal = userPrincipalService.toPrincipal(user);
        auditService.recordFor(user.getId(), user.getUsername(), "LOGIN", "User", user.getId(), "Inicio de sesion");
        return buildTokenResponse(principal, user, httpRequest);
    }

    @Override
    @Transactional
    public TokenResponse refresh(String refreshToken, HttpServletRequest httpRequest) {
        RefreshToken stored = refreshTokenRepository.findByTokenHash(hash(refreshToken))
                .orElseThrow(() -> new ApiException(ErrorCode.TOKEN_INVALID, "El token de refresco no es valido"));

        if (!stored.isUsable()) {
            refreshTokenRepository.revokeAllForUser(stored.getUser().getId(), OffsetDateTime.now());
            throw new ApiException(ErrorCode.TOKEN_EXPIRED, "La sesion expiro, vuelva a iniciar sesion");
        }

        User user = userRepository.findDetailedById(stored.getUser().getId())
                .orElseThrow(() -> ResourceNotFoundException.of("Usuario", stored.getUser().getId()));
        assertAccountUsable(user);

        stored.setRevokedAt(OffsetDateTime.now());
        AppUserDetails principal = userPrincipalService.loadById(user.getId());
        return buildTokenResponse(principal, user, httpRequest);
    }

    @Override
    @Transactional
    public void logout(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            return;
        }
        refreshTokenRepository.findByTokenHash(hash(refreshToken)).ifPresent(token -> {
            token.setRevokedAt(OffsetDateTime.now());
            auditService.recordFor(token.getUser().getId(), token.getUser().getUsername(),
                    "LOGOUT", "User", token.getUser().getId(), "Cierre de sesion");
        });
    }

    @Override
    @Transactional
    public void logoutAll(Long userId) {
        refreshTokenRepository.revokeAllForUser(userId, OffsetDateTime.now());
    }

    @Override
    @Transactional(readOnly = true)
    public AuthenticatedUserResponse currentUser(Long userId) {
        User user = userRepository.findDetailedById(userId)
                .orElseThrow(() -> ResourceNotFoundException.of("Usuario", userId));
        return toAuthenticatedUser(userPrincipalService.toPrincipal(user), user);
    }

    @Override
    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        if (!request.newPassword().equals(request.confirmPassword())) {
            throw new BusinessException("La confirmacion no coincide con la nueva contrasenia");
        }
        User user = userRepository.findDetailedById(userId)
                .orElseThrow(() -> ResourceNotFoundException.of("Usuario", userId));
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new ApiException(ErrorCode.INVALID_CREDENTIALS, "La contrasenia actual es incorrecta");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new BusinessException("La nueva contrasenia debe ser distinta de la actual");
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setMustChangePassword(false);
        user.setPasswordChangedAt(OffsetDateTime.now());
        refreshTokenRepository.revokeAllForUser(userId, OffsetDateTime.now());
        userPrincipalService.evict(userId);
        auditService.record("PASSWORD_CHANGED", "User", userId, "El usuario cambio su contrasenia");
    }

    private void assertAccountUsable(User user) {
        if (user.getStatus() == UserStatus.INACTIVE) {
            throw new ApiException(ErrorCode.ACCOUNT_DISABLED, "El usuario se encuentra inactivo");
        }
        if (user.isCurrentlyLocked()) {
            throw new ApiException(ErrorCode.ACCOUNT_LOCKED,
                    "El usuario se encuentra bloqueado, contacte al administrador");
        }
    }

    private void registerFailedAttempt(User user) {
        int attempts = user.getFailedAttempts() == null ? 1 : user.getFailedAttempts() + 1;
        user.setFailedAttempts(attempts);
        int maxAttempts = appProperties.security().maxFailedAttempts();
        if (attempts >= maxAttempts) {
            user.setLockedUntil(OffsetDateTime.now().plusMinutes(appProperties.security().lockDurationMinutes()));
            user.setFailedAttempts(0);
            auditService.recordFor(user.getId(), user.getUsername(), "USER_LOCKED", "User", user.getId(),
                    "Bloqueo automatico por intentos fallidos");
        }
        userPrincipalService.evict(user.getId());
    }

    private TokenResponse buildTokenResponse(AppUserDetails principal, User user, HttpServletRequest httpRequest) {
        String accessToken = jwtService.generateAccessToken(principal);
        String refreshToken = issueRefreshToken(user, httpRequest);
        return new TokenResponse(
                accessToken,
                refreshToken,
                TOKEN_TYPE,
                jwtService.accessTokenExpiresInSeconds(),
                toAuthenticatedUser(principal, user));
    }

    private AuthenticatedUserResponse toAuthenticatedUser(AppUserDetails principal, User user) {
        return new AuthenticatedUserResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getPerson().getFullName(),
                user.getRole().getCode(),
                user.getRole().getName(),
                user.getPerson().getId(),
                principal.getStudentId(),
                principal.getTeacherId(),
                user.getPerson().getPhotoFile() == null
                        ? null
                        : "/files/" + user.getPerson().getPhotoFile().getId() + "/download",
                user.isMustChangePassword(),
                roleAccessService.menuFor(user.getRole().getCode()));
    }

    private String issueRefreshToken(User user, HttpServletRequest httpRequest) {
        byte[] bytes = new byte[REFRESH_TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .tokenHash(hash(rawToken))
                .expiresAt(OffsetDateTime.now().plusDays(appProperties.jwt().refreshTokenDays()))
                .userAgent(httpRequest == null ? null : truncate(httpRequest.getHeader("User-Agent"), 255))
                .ipAddress(httpRequest == null ? null : httpRequest.getRemoteAddr())
                .createdAt(OffsetDateTime.now())
                .build();
        refreshTokenRepository.save(refreshToken);
        return rawToken;
    }

    private String hash(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("No se pudo calcular el hash del token", ex);
        }
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
