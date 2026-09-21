package com.quinvoracode.iecmcr.security.jwt;

import com.quinvoracode.iecmcr.config.AppProperties;
import com.quinvoracode.iecmcr.security.core.AppUserDetails;
import com.quinvoracode.iecmcr.shared.exception.ApiException;
import com.quinvoracode.iecmcr.shared.exception.ErrorCode;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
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

    public JwtServiceImpl(AppProperties properties) {
        this.properties = properties.jwt();
        byte[] keyBytes = this.properties.secret().getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            throw new IllegalStateException("La clave JWT debe tener al menos 32 caracteres");
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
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
        try {
            Claims claims = parse(token);
            return TYPE_ACCESS.equals(claims.get(CLAIM_TYPE, String.class));
        } catch (ApiException ex) {
            return false;
        }
    }

    @Override
    public long accessTokenExpiresInSeconds() {
        return properties.accessTokenMinutes() * 60;
    }

    private Claims parse(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(signingKey)
                    .requireIssuer(properties.issuer())
                    .clockSkewSeconds(properties.clockSkewSeconds())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (ExpiredJwtException ex) {
            throw new ApiException(ErrorCode.TOKEN_EXPIRED, "El token de acceso expiro");
        } catch (JwtException | IllegalArgumentException ex) {
            throw new ApiException(ErrorCode.TOKEN_INVALID, "El token de acceso no es valido");
        }
    }
}
