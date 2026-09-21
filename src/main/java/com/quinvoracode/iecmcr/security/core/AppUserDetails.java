package com.quinvoracode.iecmcr.security.core;

import com.quinvoracode.iecmcr.identity.enums.RoleCode;
import com.quinvoracode.iecmcr.identity.enums.UserStatus;
import lombok.Builder;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.Map;

@Getter
@Builder
public class AppUserDetails implements UserDetails {

    private final Long id;
    private final String username;
    private final String password;
    private final Long roleId;
    private final RoleCode roleCode;
    private final Long personId;
    private final Long studentId;
    private final Long teacherId;
    private final String fullName;
    private final UserStatus status;
    private final boolean mustChangePassword;
    private final boolean locked;
    private final Map<String, ModulePermission> permissions;

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority(roleCode.authority()));
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return !locked;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return status == UserStatus.ACTIVE;
    }

    public boolean isDirector() {
        return roleCode == RoleCode.DIRECTOR;
    }

    public ModulePermission permissionFor(String moduleCode) {
        if (isDirector()) {
            return ModulePermission.full(moduleCode);
        }
        return permissions.getOrDefault(moduleCode, ModulePermission.none(moduleCode));
    }
}
