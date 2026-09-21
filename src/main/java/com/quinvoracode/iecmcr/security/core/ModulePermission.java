package com.quinvoracode.iecmcr.security.core;

public record ModulePermission(
        String moduleCode,
        boolean canView,
        boolean canCreate,
        boolean canUpdate,
        boolean canDelete
) {

    public static ModulePermission full(String moduleCode) {
        return new ModulePermission(moduleCode, true, true, true, true);
    }

    public static ModulePermission none(String moduleCode) {
        return new ModulePermission(moduleCode, false, false, false, false);
    }
}
