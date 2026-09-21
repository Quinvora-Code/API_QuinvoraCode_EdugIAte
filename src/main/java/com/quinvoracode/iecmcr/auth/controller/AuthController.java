package com.quinvoracode.iecmcr.auth.controller;

import com.quinvoracode.iecmcr.auth.dto.AuthenticatedUserResponse;
import com.quinvoracode.iecmcr.auth.dto.ChangePasswordRequest;
import com.quinvoracode.iecmcr.auth.dto.LoginRequest;
import com.quinvoracode.iecmcr.auth.dto.RefreshTokenRequest;
import com.quinvoracode.iecmcr.auth.dto.TokenResponse;
import com.quinvoracode.iecmcr.auth.service.AuthService;
import com.quinvoracode.iecmcr.security.core.AppUserDetails;
import com.quinvoracode.iecmcr.security.core.CurrentUser;
import com.quinvoracode.iecmcr.shared.dto.MessageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Autenticacion")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "Inicia sesion y entrega los tokens de acceso")
    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest request,
                                               HttpServletRequest httpRequest) {
        return ResponseEntity.ok(authService.login(request, httpRequest));
    }

    @Operation(summary = "Renueva el token de acceso a partir del token de refresco")
    @PostMapping("/refresh")
    public ResponseEntity<TokenResponse> refresh(@Valid @RequestBody RefreshTokenRequest request,
                                                 HttpServletRequest httpRequest) {
        return ResponseEntity.ok(authService.refresh(request.refreshToken(), httpRequest));
    }

    @Operation(summary = "Cierra la sesion actual")
    @PostMapping("/logout")
    public ResponseEntity<MessageResponse> logout(@RequestBody(required = false) RefreshTokenRequest request) {
        authService.logout(request == null ? null : request.refreshToken());
        return ResponseEntity.ok(MessageResponse.of("Sesion finalizada"));
    }

    @Operation(summary = "Cierra todas las sesiones activas del usuario")
    @PostMapping("/logout-all")
    public ResponseEntity<MessageResponse> logoutAll(@CurrentUser AppUserDetails user) {
        authService.logoutAll(user.getId());
        return ResponseEntity.ok(MessageResponse.of("Se cerraron todas las sesiones"));
    }

    @Operation(summary = "Datos del usuario autenticado y modulos habilitados")
    @GetMapping("/me")
    public ResponseEntity<AuthenticatedUserResponse> me(@CurrentUser AppUserDetails user) {
        return ResponseEntity.ok(authService.currentUser(user.getId()));
    }

    @Operation(summary = "Cambia la contrasenia del usuario autenticado")
    @PostMapping("/change-password")
    public ResponseEntity<MessageResponse> changePassword(@CurrentUser AppUserDetails user,
                                                          @Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(user.getId(), request);
        return ResponseEntity.ok(MessageResponse.of("Contrasenia actualizada correctamente"));
    }
}
