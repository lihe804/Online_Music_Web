package com.soundemotion.user.dto;

import com.soundemotion.user.UserEntity;
import java.time.format.DateTimeFormatter;

public final class UserDtos {

    private UserDtos() {
    }

    public record UserResponse(
            String id,
            String email,
            String displayName,
            String avatarUrl,
            String role,
            String createdAt
    ) {
        public static UserResponse from(UserEntity entity) {
            return new UserResponse(
                    entity.getId(),
                    entity.getEmail(),
                    entity.getDisplayName(),
                    entity.getAvatarUrl(),
                    entity.getRole().name(),
                    DateTimeFormatter.ISO_INSTANT.format(entity.getCreatedAt())
            );
        }
    }

    public record MeResponse(boolean authenticated, UserResponse user) {
    }
}
