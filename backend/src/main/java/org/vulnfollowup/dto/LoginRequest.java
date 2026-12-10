package org.vulnfollowup.dto;

import jakarta.validation.constraints.NotBlank;

/** Cuerpo de POST /api/auth/login. */
public record LoginRequest(@NotBlank String username, @NotBlank String password) {
}
