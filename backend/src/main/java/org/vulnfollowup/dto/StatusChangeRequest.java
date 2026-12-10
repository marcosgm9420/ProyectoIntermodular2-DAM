package org.vulnfollowup.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Cuerpo de PATCH /api/vulnerabilities/{id}/status.
 * Que el salto de estado este permitido (p. ej. no pasar de OPEN a CLOSED)
 * lo comprueba el servicio y responde 409 si no lo esta.
 */
public record StatusChangeRequest(

        @NotBlank @Pattern(regexp = "OPEN|PENDING_REMEDIATION|RESOLVED|CLOSED",
                message = "debe ser OPEN, PENDING_REMEDIATION, RESOLVED o CLOSED")
        String status,

        // Responsable de la remediacion: obligatorio si el nuevo estado no es OPEN
        Long assigneeId,

        // Motivo del cambio; se guarda en remediation_comment
        @NotBlank
        String comment
) {
}
