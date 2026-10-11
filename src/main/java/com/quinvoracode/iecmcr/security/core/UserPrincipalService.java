package com.quinvoracode.iecmcr.security.core;

import com.quinvoracode.iecmcr.config.CacheConfig;
import com.quinvoracode.iecmcr.identity.entity.User;
import com.quinvoracode.iecmcr.identity.repository.UserRepository;
import com.quinvoracode.iecmcr.student.repository.StudentRepository;
import com.quinvoracode.iecmcr.teacher.repository.TeacherRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class UserPrincipalService {

    private final UserRepository userRepository;
    private final RolePermissionCache rolePermissionCache;
    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;

    @Transactional(readOnly = true)
    @Cacheable(cacheNames = CacheConfig.USER_PRINCIPALS, key = "#userId")
    public AppUserDetails loadById(Long userId) {
        User user = userRepository.findDetailedById(userId)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));
        return toPrincipal(user);
    }

    @Transactional(readOnly = true)
    public AppUserDetails loadByUsernameOrEmail(String identifier) {
        User user = userRepository.findByUsernameOrEmail(identifier)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));
        return toPrincipal(user);
    }

    @CacheEvict(cacheNames = CacheConfig.USER_PRINCIPALS, key = "#userId")
    public void evict(Long userId) {
    }

    @CacheEvict(cacheNames = CacheConfig.USER_PRINCIPALS, allEntries = true)
    public void evictAll() {
    }

    public AppUserDetails toPrincipal(User user) {
        Map<String, ModulePermission> permissions = rolePermissionCache.permissionsOf(user.getRole().getCode());

        Long personId = user.getPerson().getId();
        Long studentId = studentRepository.findIdByPersonId(personId).orElse(null);
        Long teacherId = teacherRepository.findIdByPersonId(personId).orElse(null);

        return AppUserDetails.builder()
                .id(user.getId())
                .username(user.getUsername())
                .password(user.getPasswordHash())
                .roleId(user.getRole().getId())
                .roleCode(user.getRole().getCode())
                .personId(personId)
                .studentId(studentId)
                .teacherId(teacherId)
                .fullName(user.getPerson().getFullName())
                .status(user.getStatus())
                .mustChangePassword(user.isMustChangePassword())
                .locked(user.isCurrentlyLocked())
                .permissions(permissions)
                .build();
    }
}
