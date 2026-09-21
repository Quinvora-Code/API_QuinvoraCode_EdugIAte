package com.quinvoracode.iecmcr.identity.service;

import com.quinvoracode.iecmcr.identity.dto.ResetPasswordRequest;
import com.quinvoracode.iecmcr.identity.dto.UserCreateRequest;
import com.quinvoracode.iecmcr.identity.dto.UserResponse;
import com.quinvoracode.iecmcr.identity.dto.UserUpdateRequest;
import com.quinvoracode.iecmcr.identity.entity.Person;
import com.quinvoracode.iecmcr.identity.entity.User;
import com.quinvoracode.iecmcr.identity.enums.RoleCode;
import com.quinvoracode.iecmcr.identity.enums.UserStatus;
import com.quinvoracode.iecmcr.shared.dto.PageResponse;
import org.springframework.data.domain.Pageable;

public interface UserService {

    PageResponse<UserResponse> search(String search, RoleCode role, UserStatus status, Pageable pageable);

    UserResponse get(Long userId);

    UserResponse create(UserCreateRequest request);

    UserResponse update(Long userId, UserUpdateRequest request);

    String resetPassword(Long userId, ResetPasswordRequest request);

    UserResponse changeStatus(Long userId, UserStatus status);

    UserResponse unlock(Long userId);

    User provisionAccount(Person person, RoleCode roleCode, String username, String rawPassword);

    String buildUsername(Person person, String suffix);
}
