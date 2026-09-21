package com.quinvoracode.iecmcr.security.jwt;

import com.quinvoracode.iecmcr.security.core.AppUserDetails;

public interface JwtService {

    String generateAccessToken(AppUserDetails user);

    Long extractUserId(String token);

    boolean isValid(String token);

    long accessTokenExpiresInSeconds();
}
