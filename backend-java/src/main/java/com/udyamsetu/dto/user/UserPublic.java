package com.udyamsetu.dto.user;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.udyamsetu.entity.UserEntity;
import java.time.Instant;
import java.util.UUID;

public record UserPublic(
        UUID id,
        @JsonProperty("full_name") String fullName,
        String email,
        @JsonProperty("phone_number") String phoneNumber,
        @JsonProperty("preferred_language") String preferredLanguage,
        @JsonProperty("is_active") boolean isActive,
        @JsonProperty("is_verified") boolean isVerified,
        @JsonProperty("created_at") Instant createdAt
) {
    public static UserPublic from(UserEntity user) {
        return new UserPublic(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhoneNumber(),
                user.getPreferredLanguage(),
                user.isActive(),
                user.isVerified(),
                user.getCreatedAt()
        );
    }
}
