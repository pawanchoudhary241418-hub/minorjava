package com.udyamsetu.security;

import com.udyamsetu.entity.UserEntity;
import java.util.UUID;

public record UserPrincipal(UserEntity user, UUID sessionId) {
    public UUID id() {
        return user.getId();
    }

    public String email() {
        return user.getEmail();
    }
}
