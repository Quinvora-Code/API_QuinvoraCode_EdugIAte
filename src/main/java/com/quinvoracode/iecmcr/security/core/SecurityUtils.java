package com.quinvoracode.iecmcr.security.core;

import com.quinvoracode.iecmcr.identity.enums.RoleCode;
import com.quinvoracode.iecmcr.shared.exception.AccessDeniedOperationException;
import com.quinvoracode.iecmcr.shared.exception.ApiException;
import com.quinvoracode.iecmcr.shared.exception.ErrorCode;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static AppUserDetails currentUserOrNull() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AppUserDetails details)) {
            return null;
        }
        return details;
    }

    public static AppUserDetails currentUser() {
        AppUserDetails details = currentUserOrNull();
        if (details == null) {
            throw new ApiException(ErrorCode.TOKEN_INVALID, "No existe una sesion activa");
        }
        return details;
    }

    public static Long currentUserIdOrNull() {
        AppUserDetails details = currentUserOrNull();
        return details == null ? null : details.getId();
    }

    public static Long currentUserId() {
        return currentUser().getId();
    }

    public static Long currentStudentId() {
        Long studentId = currentUser().getStudentId();
        if (studentId == null) {
            throw new AccessDeniedOperationException("El usuario autenticado no esta asociado a un alumno");
        }
        return studentId;
    }

    public static Long currentTeacherId() {
        Long teacherId = currentUser().getTeacherId();
        if (teacherId == null) {
            throw new AccessDeniedOperationException("El usuario autenticado no esta asociado a un docente");
        }
        return teacherId;
    }

    public static boolean hasRole(RoleCode roleCode) {
        AppUserDetails details = currentUserOrNull();
        return details != null && details.getRoleCode() == roleCode;
    }

    public static boolean isAdministrative() {
        AppUserDetails details = currentUserOrNull();
        return details != null && details.getRoleCode().isAdministrative();
    }
}
