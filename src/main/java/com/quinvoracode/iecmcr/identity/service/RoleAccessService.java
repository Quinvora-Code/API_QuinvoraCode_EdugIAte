package com.quinvoracode.iecmcr.identity.service;

import com.quinvoracode.iecmcr.identity.dto.ModulePermissionResponse;
import com.quinvoracode.iecmcr.identity.dto.RoleAccessResponse;
import com.quinvoracode.iecmcr.identity.dto.RoleResponse;
import com.quinvoracode.iecmcr.identity.dto.UpdateRoleAccessRequest;
import com.quinvoracode.iecmcr.identity.enums.RoleCode;

import java.util.List;

public interface RoleAccessService {

    List<RoleResponse> listRoles();

    List<ModulePermissionResponse> listModules();

    RoleAccessResponse getRoleAccess(RoleCode roleCode);

    List<RoleAccessResponse> listConfigurableRoleAccess();

    RoleAccessResponse updateRoleAccess(RoleCode roleCode, UpdateRoleAccessRequest request);

    List<ModulePermissionResponse> menuFor(RoleCode roleCode);
}
