package org.vulnfollowup.dto;

import java.time.Instant;

/** Respuesta del login: el token que el cliente manda despues en "Authorization: Bearer ...". */
public record LoginResponse(String token, String username, String role, Instant expiresAt) {
}
