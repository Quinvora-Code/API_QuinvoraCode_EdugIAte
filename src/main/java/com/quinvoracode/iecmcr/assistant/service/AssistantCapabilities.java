package com.quinvoracode.iecmcr.assistant.service;

import com.quinvoracode.iecmcr.assistant.data.DataAccessScope;
import com.quinvoracode.iecmcr.identity.enums.RoleCode;
import com.quinvoracode.iecmcr.security.access.AppModules;
import com.quinvoracode.iecmcr.security.core.AppUserDetails;
import com.quinvoracode.iecmcr.security.core.ModulePermission;

/**
 * Lo que el asistente puede hacer para este usuario. Sale de los mismos permisos por modulo
 * que usa el resto del portal, asi que direccion lo controla desde Control de Accesos.
 */
public record AssistantCapabilities(
        boolean chat,
        boolean proponer,
        boolean confirmar,
        boolean consultarDatos,
        boolean anuncios,
        boolean trabajos
) {

    public static AssistantCapabilities of(AppUserDetails user) {
        ModulePermission asistente = user.permissionFor(AppModules.AI_ASSISTANT);
        ModulePermission datos = user.permissionFor(AppModules.AI_DATA_QUERY);
        RoleCode role = user.getRoleCode();

        boolean puedeAnuncios = puedeCrear(user, AppModules.TEACHER_ANNOUNCEMENTS)
                || puedeCrear(user, AppModules.ADMIN_ANNOUNCEMENTS);
        boolean puedeTrabajos = puedeCrear(user, AppModules.TEACHER_ASSIGNMENTS);

        return new AssistantCapabilities(
                asistente.canView(),
                asistente.canView() && asistente.canCreate(),
                asistente.canView() && asistente.canUpdate(),
                asistente.canView() && datos.canView() && DataAccessScope.allowsQueries(role),
                asistente.canCreate() && puedeAnuncios,
                asistente.canCreate() && puedeTrabajos);
    }

    private static boolean puedeCrear(AppUserDetails user, String moduleCode) {
        ModulePermission permission = user.permissionFor(moduleCode);
        return permission.canView() && permission.canCreate();
    }
}
