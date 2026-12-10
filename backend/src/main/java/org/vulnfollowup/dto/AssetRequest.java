package org.vulnfollowup.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Cuerpo de POST /api/assets (alta de un activo). */
public record AssetRequest(
        @NotBlank @Pattern(regexp = "^AST-[0-9]{3,}$", message = "debe tener el formato AST-001")
        String code,
        @NotBlank @Size(max = 120)
        String name,
        @NotBlank @Pattern(regexp = "API|SERVER|DATABASE|APPLICATION|NETWORK|OTHER",
                message = "debe ser API, SERVER, DATABASE, APPLICATION, NETWORK u OTHER")
        String type,
        // Responsable del activo (id de un usuario)
        @NotNull
        Long ownerId,
        @NotBlank @Pattern(regexp = "PRODUCTION|STAGING|DEVELOPMENT",
                message = "debe ser PRODUCTION, STAGING o DEVELOPMENT")
        String environment
) {
}
