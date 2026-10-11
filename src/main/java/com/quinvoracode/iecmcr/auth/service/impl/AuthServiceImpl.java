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
import com.quinvoracode.iecmcr.shared.tx.Transactions;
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
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final String TOKEN_TYPE = "Bearer";
    private static final int REFRESH_TOKEN_BYTES = 48;
    private static final Duration ROTATION_GRACE = Duration.ofSeconds(60);
    private static final Pattern BCRYPT_COST = Pattern.compile("^\\$2[abxy]?\\$(\\d{2})\\$");

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final UserPrincipalService userPrincipalService;
    private final RoleAccessService roleAccessService;
    private final AuditService auditService;
    private final AppProperties appProperties;
    private final Transactions transactions;
    private final SecureRandom secureRandom = new SecureRandom();

    /**
     * El login se arma en tramos: lectura corta, verificacion de BCrypt sin transaccion (es la parte mas
     * costosa y antes retenia una conexion del pool) y escritura corta. Cada intento fallido se confirma en
     * su propia transaccion; antes el rollback de la excepcion lo deshacia y el bloqueo nunca se aplicaba.
     */
    @Override
    public TokenResponse login(LoginRequest request, HttpServletRequest httpRequest) {
        String identifier = request.username().trim();
        LoginCandidate candidate = transactions.read(() -> userRepository.findByUsernameOrEmail(identifier)
                .map(LoginCandidate::of)
                .orElse(null));
        if (candidate == null) {
            throw new ApiException(ErrorCode.INVALID_CREDENTIALS, "Usuario o contrasenia incorrectos");
        }
        assertAccountUsable(candidate.status(), candidate.locked());

        if (!passwordEncoder.matches(request.password(), candidate.passwordHash())) {
            transactions.write(() -> registerFailedAttempt(candidate.id(), candidate.username()));
            throw new ApiException(ErrorCode.INVALID_CREDENTIALS, "Usuario o contrasenia incorrectos");
        }
        String upgradedHash = needsRehash(candidate.passwordHash()) ? passwordEncoder.encode(request.password()) : null;

        return transactions.write(() -> {
            if (userRepository.recordSuccessfulLogin(candidate.id(), OffsetDateTime.now()) == 0) {
                User current = userRepository.findDetailedById(candidate.id())
                        .orElseThrow(() -> new ApiException(ErrorCode.INVALID_CREDENTIALS, "Usuario o contrasenia incorrectos"));
                assertAccountUsable(current.getStatus(), current.isCurrentlyLocked());
                throw new ApiException(ErrorCode.INVALID_CREDENTIALS, "Usuario o contrasenia incorrectos");
            }
            if (upgradedHash != null) {
                userRepository.replacePasswordHash(candidate.id(), candidate.passwordHash(), upgradedHash);
            }
            userPrincipalService.evict(candidate.id());

            User user = userRepository.findDetailedById(candidate.id())
                    .orElseThrow(() -> new ApiException(ErrorCode.INVALID_CREDENTIALS, "Usuario o contrasenia incorrectos"));
            AppUserDetails principal = userPrincipalService.toPrincipal(user);
            auditService.recordFor(user.getId(), user.getUsername(), "LOGIN", "User", user.getId(), "Inicio de sesion");
            return buildTokenResponse(principal, user, httpRequest);
        });
    }

    /**
     * Rota el token de refresco. Si llega un token ya rotado hace instantes (dos pestanias renovando a la vez)
     * solo se rechaza; si llega uno rotado hace tiempo se considera robado y se cierran todas las sesiones.
     * Ese cierre se confirma aunque la peticion termine con error (noRollbackFor).
     */
    @Override
    @Transactional(noRollbackFor = ApiException.class)
    public TokenResponse refresh(String refreshToken, HttpServletRequest httpRequest) {
        RefreshToken stored = refreshTokenRepository.findByTokenHash(hash(refreshToken))
                .orElseThrow(() -> new ApiException(ErrorCode.TOKEN_INVALID, "El token de refresco no es valido"));

        OffsetDateTime now = OffsetDateTime.now();
        if (stored.getRevokedAt() != null) {
            if (stored.getRevokedAt().isAfter(now.minus(ROTATION_GRACE))) {
                throw new ApiException(ErrorCode.TOKEN_INVALID, "La sesion ya se renovo en otra ventana");
            }
            refreshTokenRepository.revokeAllForUser(stored.getUser().getId(), now);
            throw new ApiException(ErrorCode.TOKEN_EXPIRED, "La sesion expiro, vuelva a iniciar sesion");
        }
        if (!stored.getExpiresAt().isAfter(now)) {
            throw new ApiException(ErrorCode.TOKEN_EXPIRED, "La sesion expiro, vuelva a iniciar sesion");
        }

        User user = userRepository.findDetailedById(stored.getUser().getId())
                .orElseThrow(() -> ResourceNotFoundException.of("Usuario", stored.getUser().getId()));
        assertAccountUsable(user.getStatus(), user.isCurrentlyLocked());

        stored.setRevokedAt(now);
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
        return toAuthenticatedUser(userPrincipalService.loadById(userId), user);
    }

    @Override
    public void changePassword(Long userId, ChangePasswordRequest request) {
        if (!request.newPassword().equals(request.confirmPassword())) {
            throw new BusinessException("La confirmacion no coincide con la nueva contrasenia");
        }
        String currentHash = transactions.read(() -> userRepository.findDetailedById(userId)
                .map(User::getPasswordHash)
                .orElseThrow(() -> ResourceNotFoundException.of("Usuario", userId)));
        // Las tres operaciones de BCrypt corren sin transaccion abierta
        if (!passwordEncoder.matches(request.currentPassword(), currentHash)) {
            throw new ApiException(ErrorCode.INVALID_CREDENTIALS, "La contrasenia actual es incorrecta");
        }
        if (passwordEncoder.matches(request.newPassword(), currentHash)) {
            throw new BusinessException("La nueva contrasenia debe ser distinta de la actual");
        }
        String newHash = passwordEncoder.encode(request.newPassword());

        transactions.write(() -> {
            User user = userRepository.findDetailedById(userId)
                    .orElseThrow(() -> ResourceNotFoundException.of("Usuario", userId));
            if (!user.getPasswordHash().equals(currentHash)) {
                throw new BusinessException("La contrasenia cambio mientras se procesaba la solicitud, intente de nuevo");
            }
            user.setPasswordHash(newHash);
            user.setMustChangePassword(false);
            user.setPasswordChangedAt(OffsetDateTime.now());
            refreshTokenRepository.revokeAllForUser(userId, OffsetDateTime.now());
            userPrincipalService.evict(userId);
            auditService.record("PASSWORD_CHANGED", "User", userId, "El usuario cambio su contrasenia");
        });
    }

    private void assertAccountUsable(UserStatus status, boolean locked) {
        if (status == UserStatus.INACTIVE) {
            throw new ApiException(ErrorCode.ACCOUNT_DISABLED, "El usuario se encuentra inactivo");
        }
        if (locked) {
            throw new ApiException(ErrorCode.ACCOUNT_LOCKED,
                    "El usuario se encuentra bloqueado, contacte al administrador");
        }
    }

    /** Incremento atomico: dos intentos fallidos simultaneos no se pisan. */
    private void registerFailedAttempt(Long userId, String username) {
        userRepository.incrementFailedAttempts(userId);
        int attempts = userRepository.findFailedAttempts(userId).orElse(0);
        if (attempts >= appProperties.security().maxFailedAttempts()) {
            userRepository.lockUntil(userId,
                    OffsetDateTime.now().plusMinutes(appProperties.security().lockDurationMinutes()));
            auditService.recordFor(userId, username, "USER_LOCKED", "User", userId,
                    "Bloqueo automatico por intentos fallidos");
        }
        userPrincipalService.evict(userId);
    }

    /** Los hashes creados con otro costo de BCrypt se regeneran con el costo configurado. */
    private boolean needsRehash(String encodedPassword) {
        Matcher matcher = BCRYPT_COST.matcher(encodedPassword == null ? "" : encodedPassword);
        return matcher.find()
                && Integer.parseInt(matcher.group(1)) != appProperties.security().bcryptStrength();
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

    /** Lo minimo para validar credenciales sin mantener la entidad ni la transaccion abiertas. */
    private record LoginCandidate(Long id, String username, String passwordHash, UserStatus status, boolean locked) {

        static LoginCandidate of(User user) {
            return new LoginCandidate(user.getId(), user.getUsername(), user.getPasswordHash(),
                    user.getStatus(), user.isCurrentlyLocked());
        }
    }
}
