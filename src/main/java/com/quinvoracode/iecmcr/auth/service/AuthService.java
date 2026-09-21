package com.quinvoracode.iecmcr.auth.service;

import com.quinvoracode.iecmcr.auth.dto.AuthenticatedUserResponse;
import com.quinvoracode.iecmcr.auth.dto.ChangePasswordRequest;
import com.quinvoracode.iecmcr.auth.dto.LoginRequest;
import com.quinvoracode.iecmcr.auth.dto.TokenResponse;
import jakarta.servlet.http.HttpServletRequest;

public interface AuthService {

    TokenResponse login(LoginRequest request, HttpServletRequest httpRequest);

    TokenResponse refresh(String refreshToken, HttpServletRequest httpRequest);

    void logout(String refreshToken);

    void logoutAll(Long userId);

    AuthenticatedUserResponse currentUser(Long userId);

    void changePassword(Long userId, ChangePasswordRequest request);
}
