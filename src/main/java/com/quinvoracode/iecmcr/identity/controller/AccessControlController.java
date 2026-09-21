package com.quinvoracode.iecmcr.identity.controller;

import com.quinvoracode.iecmcr.identity.dto.ModulePermissionResponse;
import com.quinvoracode.iecmcr.identity.dto.RoleAccessResponse;
import com.quinvoracode.iecmcr.identity.dto.RoleResponse;
import com.quinvoracode.iecmcr.identity.dto.UpdateRoleAccessRequest;
import com.quinvoracode.iecmcr.identity.enums.RoleCode;
import com.quinvoracode.iecmcr.identity.service.RoleAccessService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Control de accesos")
@RestController
@RequestMapping("/access-control")
@RequiredArgsConstructor
public class AccessControlController {

    private final RoleAccessService roleAccessService;

    @Operation(summary = "Roles disponibles en el sistema")
    @GetMapping("/roles")
    @PreAuthorize("@access.canView('ADMIN_ACCESS_CONTROL')")
    public ResponseEntity<List<RoleResponse>> roles() {
        return ResponseEntity.ok(roleAccessService.listRoles());
    }

    @Operation(summary = "Catalogo de modulos del sistema")
    @GetMapping("/modules")
    @PreAuthorize("@access.canView('ADMIN_ACCESS_CONTROL')")
    public ResponseEntity<List<ModulePermissionResponse>> modules() {
        return ResponseEntity.ok(roleAccessService.listModules());
    }

    @Operation(summary = "Accesos configurables de docentes y secretaria")
    @GetMapping("/roles/configurable")
    @PreAuthorize("@access.canView('ADMIN_ACCESS_CONTROL')")
    public ResponseEntity<List<RoleAccessResponse>> configurableRoles() {
        return ResponseEntity.ok(roleAccessService.listConfigurableRoleAccess());
    }

    @Operation(summary = "Accesos asignados a un rol")
    @GetMapping("/roles/{roleCode}")
    @PreAuthorize("@access.canView('ADMIN_ACCESS_CONTROL')")
    public ResponseEntity<RoleAccessResponse> roleAccess(@PathVariable RoleCode roleCode) {
        return ResponseEntity.ok(roleAccessService.getRoleAccess(roleCode));
    }

    @Operation(summary = "Actualiza los modulos habilitados para un rol")
    @PutMapping("/roles/{roleCode}")
    @PreAuthorize("@access.canUpdate('ADMIN_ACCESS_CONTROL')")
    public ResponseEntity<RoleAccessResponse> updateRoleAccess(@PathVariable RoleCode roleCode,
                                                               @Valid @RequestBody UpdateRoleAccessRequest request) {
        return ResponseEntity.ok(roleAccessService.updateRoleAccess(roleCode, request));
    }
}
