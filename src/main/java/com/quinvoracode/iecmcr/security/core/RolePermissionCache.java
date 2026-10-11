package com.quinvoracode.iecmcr.security.core;

import com.quinvoracode.iecmcr.config.CacheConfig;
import com.quinvoracode.iecmcr.identity.enums.RoleCode;
import com.quinvoracode.iecmcr.identity.repository.RoleModulePermissionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Permisos por modulo de cada rol. Son los mismos para todos los usuarios del rol, asi que se leen una vez
 * y no en cada inicio de sesion. Control de Accesos invalida la cache al guardar cambios.
 */
@Component
@RequiredArgsConstructor
public class RolePermissionCache {

    private final RoleModulePermissionRepository permissionRepository;

    @Transactional(readOnly = true)
    @Cacheable(cacheNames = CacheConfig.MODULE_PERMISSIONS, key = "#roleCode")
    public Map<String, ModulePermission> permissionsOf(RoleCode roleCode) {
        Map<String, ModulePermission> permissions = new LinkedHashMap<>();
        permissionRepository.findActiveByRoleCode(roleCode).forEach(permission ->
                permissions.put(permission.getModule().getCode(), new ModulePermission(
                        permission.getModule().getCode(),
                        permission.isCanView(),
                        permission.isCanCreate(),
                        permission.isCanUpdate(),
                        permission.isCanDelete())));
        return Collections.unmodifiableMap(permissions);
    }
}
