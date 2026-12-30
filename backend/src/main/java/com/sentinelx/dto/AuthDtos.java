package com.sentinelx.dto;

import com.sentinelx.entity.Role;
import jakarta.validation.constraints.*;
import java.time.Instant;

public final class AuthDtos {
    private AuthDtos() {
    }

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {
    }

    public record GoogleLoginRequest(@NotBlank @Size(max = 4096) String credential) {
    }

    /** Public settings the login page needs; the client id is not a secret. */
    public record AuthConfig(String googleClientId) {
    }

    public record LoginResponse(String token, Instant expiresAt, UserResponse user) {
    }

    public record UserResponse(Long id, String username, String fullName, Role role, boolean enabled, Instant createdAt,
                               String email) {
    }

    public record CreateUserRequest(
            @NotBlank @Pattern(regexp = "[a-z0-9._-]{3,50}", message = "3-50 chars: a-z 0-9 . _ -") String username,
            @NotBlank @Size(max = 100) String fullName,
            @NotBlank @Size(min = 10, max = 72) String password,
            @NotNull Role role,
            @Email @Size(max = 254) String email) {
    }

    public record UpdateUserRequest(@NotBlank @Size(max = 100) String fullName, @NotNull Role role, @NotNull Boolean enabled,
                                    @Email @Size(max = 254) String email) {
    }
}
