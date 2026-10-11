package com.quinvoracode.iecmcr.identity.service.impl;

import com.quinvoracode.iecmcr.audit.service.AuditService;
import com.quinvoracode.iecmcr.config.CacheConfig;
import com.quinvoracode.iecmcr.identity.dto.ModulePermissionRequest;
import com.quinvoracode.iecmcr.identity.dto.ModulePermissionResponse;
import com.quinvoracode.iecmcr.identity.dto.RoleAccessResponse;
import com.quinvoracode.iecmcr.identity.dto.RoleResponse;
import com.quinvoracode.iecmcr.identity.dto.UpdateRoleAccessRequest;
import com.quinvoracode.iecmcr.identity.entity.AppModule;
import com.quinvoracode.iecmcr.identity.entity.Role;
import com.quinvoracode.iecmcr.identity.entity.RoleModulePermission;
import com.quinvoracode.iecmcr.identity.enums.RoleCode;
import com.quinvoracode.iecmcr.identity.mapper.ModuleMapper;
import com.quinvoracode.iecmcr.identity.repository.AppModuleRepository;
import com.quinvoracode.iecmcr.identity.repository.RoleModulePermissionRepository;
import com.quinvoracode.iecmcr.identity.repository.RoleRepository;
import com.quinvoracode.iecmcr.identity.service.RoleAccessService;
import com.quinvoracode.iecmcr.security.core.UserPrincipalService;
import com.quinvoracode.iecmcr.shared.exception.BusinessException;
import com.quinvoracode.iecmcr.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RoleAccessServiceImpl implements RoleAccessService {

    private static final List<RoleCode> CONFIGURABLE_ROLES = List.of(RoleCode.DOCENTE, RoleCode.SECRETARIA);

    private final RoleRepository roleRepository;
    private final AppModuleRepository moduleRepository;
    private final RoleModulePermissionRepository permissionRepository;
    private final ModuleMapper moduleMapper;
    private final UserPrincipalService userPrincipalService;
    private final AuditService auditService;

    @Override
    @Transactional(readOnly = true)
    public List<RoleResponse> listRoles() {
        return roleRepository.findAll().stream().map(moduleMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ModulePermissionResponse> listModules() {
        return moduleRepository.findByActiveTrueOrderByDisplayOrderAsc().stream()
                .map(module -> new ModulePermissionResponse(
                        module.getId(), module.getCode(), module.getName(), module.getDescription(),
                        module.getCategory(), module.getFrontendPath(), module.getIcon(),
                        module.getDisplayOrder(), module.isConfigurable(), false, false, false, false))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public RoleAccessResponse getRoleAccess(RoleCode roleCode) {
        Role role = requireRole(roleCode);
        List<ModulePermissionResponse> modules = permissionRepository.findByRoleId(role.getId()).stream()
                .map(moduleMapper::toResponse)
                .toList();
        return new RoleAccessResponse(moduleMapper.toResponse(role), modules);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoleAccessResponse> listConfigurableRoleAccess() {
        return CONFIGURABLE_ROLES.stream().map(this::getRoleAccess).toList();
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = {CacheConfig.MODULE_PERMISSIONS, CacheConfig.ROLE_MENUS, CacheConfig.USER_PRINCIPALS},
            allEntries = true)
    public RoleAccessResponse updateRoleAccess(RoleCode roleCode, UpdateRoleAccessRequest request) {
        if (!CONFIGURABLE_ROLES.contains(roleCode)) {
            throw new BusinessException("Solo se pueden configurar los accesos de docentes y secretaria");
        }
        Role role = requireRole(roleCode);

        Map<String, AppModule> modulesByCode = moduleRepository.findByActiveTrueOrderByDisplayOrderAsc().stream()
                .collect(Collectors.toMap(AppModule::getCode, Function.identity()));

        for (ModulePermissionRequest requested : request.modules()) {
            AppModule module = modulesByCode.get(requested.moduleCode());
            if (module == null) {
                throw ResourceNotFoundException.of("Modulo", requested.moduleCode());
            }
            if (!module.isConfigurable()) {
                throw new BusinessException("El modulo " + module.getName() + " no admite configuracion de accesos");
            }
            RoleModulePermission permission = permissionRepository
                    .findByRoleIdAndModuleId(role.getId(), module.getId())
                    .orElseGet(() -> RoleModulePermission.builder().role(role).module(module).build());
            permission.setCanView(requested.canView());
            permission.setCanCreate(requested.canView() && requested.canCreate());
            permission.setCanUpdate(requested.canView() && requested.canUpdate());
            permission.setCanDelete(requested.canView() && requested.canDelete());
            permissionRepository.save(permission);
        }

        userPrincipalService.evictAll();
        auditService.record("ACCESS_CONTROL_UPDATED", "Role", role.getId(),
                "Se actualizaron los accesos del rol " + roleCode);
        return getRoleAccess(roleCode);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = CacheConfig.ROLE_MENUS, key = "#roleCode")
    public List<ModulePermissionResponse> menuFor(RoleCode roleCode) {
        return permissionRepository.findActiveByRoleCode(roleCode).stream()
                .filter(RoleModulePermission::isCanView)
                .map(moduleMapper::toResponse)
                .toList();
    }

    private Role requireRole(RoleCode roleCode) {
        return roleRepository.findByCode(roleCode)
                .orElseThrow(() -> ResourceNotFoundException.of("Rol", roleCode));
    }
}
