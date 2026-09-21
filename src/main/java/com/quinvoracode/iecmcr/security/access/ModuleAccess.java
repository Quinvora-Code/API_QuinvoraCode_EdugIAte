package com.quinvoracode.iecmcr.security.access;

import com.quinvoracode.iecmcr.security.core.AppUserDetails;
import com.quinvoracode.iecmcr.security.core.ModulePermission;
import com.quinvoracode.iecmcr.security.core.SecurityUtils;
import org.springframework.stereotype.Component;

@Component("access")
public class ModuleAccess {

    public boolean canView(String moduleCode) {
        return permission(moduleCode).canView();
    }

    public boolean canCreate(String moduleCode) {
        ModulePermission permission = permission(moduleCode);
        return permission.canView() && permission.canCreate();
    }

    public boolean canUpdate(String moduleCode) {
        ModulePermission permission = permission(moduleCode);
        return permission.canView() && permission.canUpdate();
    }

    public boolean canDelete(String moduleCode) {
        ModulePermission permission = permission(moduleCode);
        return permission.canView() && permission.canDelete();
    }

    public boolean canViewAny(String... moduleCodes) {
        for (String moduleCode : moduleCodes) {
            if (canView(moduleCode)) {
                return true;
            }
        }
        return false;
    }

    public boolean canCreateAny(String... moduleCodes) {
        for (String moduleCode : moduleCodes) {
            if (canCreate(moduleCode)) {
                return true;
            }
        }
        return false;
    }

    public boolean canUpdateAny(String... moduleCodes) {
        for (String moduleCode : moduleCodes) {
            if (canUpdate(moduleCode)) {
                return true;
            }
        }
        return false;
    }

    public boolean canDeleteAny(String... moduleCodes) {
        for (String moduleCode : moduleCodes) {
            if (canDelete(moduleCode)) {
                return true;
            }
        }
        return false;
    }

    private ModulePermission permission(String moduleCode) {
        AppUserDetails user = SecurityUtils.currentUserOrNull();
        if (user == null) {
            return ModulePermission.none(moduleCode);
        }
        return user.permissionFor(moduleCode);
    }
}
