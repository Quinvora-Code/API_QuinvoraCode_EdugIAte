package com.quinvoracode.iecmcr.security.access;

import com.quinvoracode.iecmcr.identity.enums.RoleCode;
import com.quinvoracode.iecmcr.identity.enums.UserStatus;
import com.quinvoracode.iecmcr.security.core.AppUserDetails;
import com.quinvoracode.iecmcr.security.core.ModulePermission;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ModuleAccessTest {

    private final ModuleAccess moduleAccess = new ModuleAccess();

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Sin sesion activa no se concede ningun permiso")
    void deniesWithoutAuthentication() {
        assertThat(moduleAccess.canView(AppModules.ADMIN_STUDENTS)).isFalse();
        assertThat(moduleAccess.canCreate(AppModules.ADMIN_STUDENTS)).isFalse();
    }

    @Test
    @DisplayName("El director tiene acceso total sin importar los permisos almacenados")
    void directorHasFullAccess() {
        authenticate(RoleCode.DIRECTOR, Map.of());

        assertThat(moduleAccess.canView(AppModules.ADMIN_ACCESS_CONTROL)).isTrue();
        assertThat(moduleAccess.canDelete(AppModules.ADMIN_USERS)).isTrue();
    }

    @Test
    @DisplayName("Las acciones de escritura requieren tambien permiso de lectura")
    void writeRequiresRead() {
        authenticate(RoleCode.DOCENTE, Map.of(
                AppModules.TEACHER_ASSIGNMENTS, new ModulePermission(AppModules.TEACHER_ASSIGNMENTS, false, true, true, true)));

        assertThat(moduleAccess.canView(AppModules.TEACHER_ASSIGNMENTS)).isFalse();
        assertThat(moduleAccess.canCreate(AppModules.TEACHER_ASSIGNMENTS)).isFalse();
        assertThat(moduleAccess.canUpdate(AppModules.TEACHER_ASSIGNMENTS)).isFalse();
    }

    @Test
    @DisplayName("Un modulo no asignado queda sin permisos")
    void unknownModuleIsDenied() {
        authenticate(RoleCode.ESTUDIANTE, Map.of(
                AppModules.STUDENT_ASSIGNMENTS, ModulePermission.full(AppModules.STUDENT_ASSIGNMENTS)));

        assertThat(moduleAccess.canView(AppModules.STUDENT_ASSIGNMENTS)).isTrue();
        assertThat(moduleAccess.canView(AppModules.ADMIN_STUDENTS)).isFalse();
        assertThat(moduleAccess.canViewAny(AppModules.ADMIN_STUDENTS, AppModules.STUDENT_ASSIGNMENTS)).isTrue();
    }

    private void authenticate(RoleCode roleCode, Map<String, ModulePermission> permissions) {
        AppUserDetails principal = AppUserDetails.builder()
                .id(1L)
                .username("usuario")
                .password("hash")
                .roleId(1L)
                .roleCode(roleCode)
                .personId(1L)
                .fullName("Usuario De Prueba")
                .status(UserStatus.ACTIVE)
                .permissions(permissions)
                .build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }
}
