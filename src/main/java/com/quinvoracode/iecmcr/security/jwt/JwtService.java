package com.quinvoracode.iecmcr.security.jwt;

import com.quinvoracode.iecmcr.security.core.AppUserDetails;

public interface JwtService {

    String generateAccessToken(AppUserDetails user);

    Long extractUserId(String token);

    boolean isValid(String token);

    /** Valida el token de acceso y devuelve su usuario en un solo paso; null si no es valido. */
    Long accessTokenUserId(String token);

    long accessTokenExpiresInSeconds();
}
