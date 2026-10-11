package com.quinvoracode.iecmcr.security.jwt;

import com.quinvoracode.iecmcr.config.AppProperties;
import com.quinvoracode.iecmcr.security.core.AppUserDetails;
import com.quinvoracode.iecmcr.shared.exception.ApiException;
import com.quinvoracode.iecmcr.shared.exception.ErrorCode;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Map;

@Slf4j
@Service
public class JwtServiceImpl implements JwtService {

    private static final String CLAIM_USERNAME = "usr";
    private static final String CLAIM_ROLE = "rol";
    private static final String CLAIM_NAME = "nom";
    private static final String CLAIM_TYPE = "typ";
    private static final String TYPE_ACCESS = "access";

    private final AppProperties.Jwt properties;
    private final SecretKey signingKey;
    private final JwtParser parser;

    public JwtServiceImpl(AppProperties properties) {
        this.properties = properties.jwt();
        byte[] keyBytes = this.properties.secret().getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            throw new IllegalStateException("La clave JWT debe tener al menos 32 caracteres");
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        // El parser es inmutable y seguro entre hilos: se arma una sola vez y no en cada peticion
        this.parser = Jwts.parser()
                .verifyWith(signingKey)
                .requireIssuer(this.properties.issuer())
                .clockSkewSeconds(this.properties.clockSkewSeconds())
                .build();
    }

    @Override
    public String generateAccessToken(AppUserDetails user) {
        Instant now = Instant.now();
        Instant expiration = now.plusSeconds(properties.accessTokenMinutes() * 60);
        return Jwts.builder()
                .issuer(properties.issuer())
                .subject(String.valueOf(user.getId()))
                .claims(Map.of(
                        CLAIM_USERNAME, user.getUsername(),
                        CLAIM_ROLE, user.getRoleCode().name(),
                        CLAIM_NAME, user.getFullName(),
                        CLAIM_TYPE, TYPE_ACCESS))
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiration))
                .signWith(signingKey)
                .compact();
    }

    @Override
    public Long extractUserId(String token) {
        return Long.valueOf(parse(token).getSubject());
    }

    @Override
    public boolean isValid(String token) {
        return accessTokenUserId(token) != null;
    }

    @Override
    public Long accessTokenUserId(String token) {
        try {
            Claims claims = parse(token);
            if (!TYPE_ACCESS.equals(claims.get(CLAIM_TYPE, String.class))) {
                return null;
            }
            return Long.valueOf(claims.getSubject());
        } catch (ApiException | NumberFormatException ex) {
            return null;
        }
    }

    @Override
    public long accessTokenExpiresInSeconds() {
        return properties.accessTokenMinutes() * 60;
    }

    private Claims parse(String token) {
        try {
            return parser.parseSignedClaims(token).getPayload();
        } catch (ExpiredJwtException ex) {
            throw new ApiException(ErrorCode.TOKEN_EXPIRED, "El token de acceso expiro");
        } catch (JwtException | IllegalArgumentException ex) {
            throw new ApiException(ErrorCode.TOKEN_INVALID, "El token de acceso no es valido");
        }
    }
}
