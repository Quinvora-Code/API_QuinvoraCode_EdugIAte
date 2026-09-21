package com.quinvoracode.iecmcr.identity.mapper;

import com.quinvoracode.iecmcr.identity.dto.UserResponse;
import com.quinvoracode.iecmcr.identity.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserMapper {

    private final PersonMapper personMapper;

    public UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getRole().getCode(),
                user.getRole().getName(),
                user.getStatus(),
                user.isMustChangePassword(),
                user.isCurrentlyLocked(),
                user.getLastLoginAt(),
                personMapper.toResponse(user.getPerson()));
    }
}
