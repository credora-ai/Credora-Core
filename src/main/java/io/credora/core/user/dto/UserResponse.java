package io.credora.core.user.dto;

import io.credora.core.user.entity.UserStatus;
import java.time.Instant;

public record UserResponse(
        Long id,
        String firstName,
        String lastName,
        String nationalId,
        String username,
        String mobile,
        String email,
        UserStatus status,
        Instant createdAt,
        Instant updatedAt) {
}
