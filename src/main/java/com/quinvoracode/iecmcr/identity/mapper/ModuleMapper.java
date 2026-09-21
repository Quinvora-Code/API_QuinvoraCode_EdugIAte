package com.quinvoracode.iecmcr.identity.mapper;

import com.quinvoracode.iecmcr.identity.dto.ModulePermissionResponse;
import com.quinvoracode.iecmcr.identity.dto.RoleResponse;
import com.quinvoracode.iecmcr.identity.entity.AppModule;
import com.quinvoracode.iecmcr.identity.entity.Role;
import com.quinvoracode.iecmcr.identity.entity.RoleModulePermission;
import org.springframework.stereotype.Component;

@Component
public class ModuleMapper {

    public ModulePermissionResponse toResponse(RoleModulePermission permission) {
        AppModule module = permission.getModule();
        return new ModulePermissionResponse(
                module.getId(),
                module.getCode(),
                module.getName(),
                module.getDescription(),
                module.getCategory(),
                module.getFrontendPath(),
                module.getIcon(),
                module.getDisplayOrder(),
                module.isConfigurable(),
                permission.isCanView(),
                permission.isCanCreate(),
                permission.isCanUpdate(),
                permission.isCanDelete());
    }

    public RoleResponse toResponse(Role role) {
        return new RoleResponse(
                role.getId(),
                role.getCode(),
                role.getName(),
                role.getDescription(),
                role.isSystemRole(),
                role.isActive());
    }
}
