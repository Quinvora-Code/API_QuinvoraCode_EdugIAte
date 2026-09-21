package com.quinvoracode.iecmcr.identity.controller;

import com.quinvoracode.iecmcr.identity.dto.ResetPasswordRequest;
import com.quinvoracode.iecmcr.identity.dto.UserCreateRequest;
import com.quinvoracode.iecmcr.identity.dto.UserResponse;
import com.quinvoracode.iecmcr.identity.dto.UserUpdateRequest;
import com.quinvoracode.iecmcr.identity.enums.RoleCode;
import com.quinvoracode.iecmcr.identity.enums.UserStatus;
import com.quinvoracode.iecmcr.identity.service.UserService;
import com.quinvoracode.iecmcr.shared.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Tag(name = "Usuarios y credenciales")
@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @Operation(summary = "Lista paginada de usuarios del sistema")
    @GetMapping
    @PreAuthorize("@access.canView('ADMIN_USERS')")
    public ResponseEntity<PageResponse<UserResponse>> search(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) RoleCode role,
            @RequestParam(required = false) UserStatus status,
            @PageableDefault(size = 20, sort = "username") Pageable pageable) {
        return ResponseEntity.ok(userService.search(search, role, status, pageable));
    }

    @Operation(summary = "Detalle de un usuario")
    @GetMapping("/{userId}")
    @PreAuthorize("@access.canView('ADMIN_USERS')")
    public ResponseEntity<UserResponse> get(@PathVariable Long userId) {
        return ResponseEntity.ok(userService.get(userId));
    }

    @Operation(summary = "Crea una credencial para una persona registrada")
    @PostMapping
    @PreAuthorize("@access.canCreate('ADMIN_USERS')")
    public ResponseEntity<UserResponse> create(@Valid @RequestBody UserCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.create(request));
    }

    @Operation(summary = "Actualiza los datos de acceso de un usuario")
    @PutMapping("/{userId}")
    @PreAuthorize("@access.canUpdate('ADMIN_USERS')")
    public ResponseEntity<UserResponse> update(@PathVariable Long userId,
                                               @Valid @RequestBody UserUpdateRequest request) {
        return ResponseEntity.ok(userService.update(userId, request));
    }

    @Operation(summary = "Restablece la contrasenia de un usuario")
    @PatchMapping("/{userId}/password")
    @PreAuthorize("@access.canUpdate('ADMIN_USERS')")
    public ResponseEntity<Map<String, String>> resetPassword(@PathVariable Long userId,
                                                             @Valid @RequestBody ResetPasswordRequest request) {
        return ResponseEntity.ok(Map.of("temporaryPassword", userService.resetPassword(userId, request)));
    }

    @Operation(summary = "Activa, desactiva o bloquea un usuario")
    @PatchMapping("/{userId}/status")
    @PreAuthorize("@access.canUpdate('ADMIN_USERS')")
    public ResponseEntity<UserResponse> changeStatus(@PathVariable Long userId,
                                                     @RequestParam UserStatus status) {
        return ResponseEntity.ok(userService.changeStatus(userId, status));
    }

    @Operation(summary = "Desbloquea un usuario tras intentos fallidos")
    @PatchMapping("/{userId}/unlock")
    @PreAuthorize("@access.canUpdate('ADMIN_USERS')")
    public ResponseEntity<UserResponse> unlock(@PathVariable Long userId) {
        return ResponseEntity.ok(userService.unlock(userId));
    }
}
