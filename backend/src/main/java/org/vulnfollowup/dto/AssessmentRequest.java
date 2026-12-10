package org.vulnfollowup.dto;

import jakarta.validation.constraints.*;

/**
 * Cuerpo de POST /api/vulnerabilities/{id}/assessment (valoracion CVSS).
 * Aqui solo se comprueba cada campo por separado.
 * Que version, vector, puntuacion y severidad sean coherentes entre si
 * lo comprueba el servicio de validacion CVSS de la Parte 3.
 */
public record AssessmentRequest(

        @NotBlank @Pattern(regexp = "3\\.1|4\\.0", message = "debe ser 3.1 o 4.0")
        String cvssVersion,

        @NotBlank @Size(max = 200)
        String vector,

        @NotNull @DecimalMin("0.0") @DecimalMax("10.0")
        Double baseScore,

        @NotBlank @Pattern(regexp = "NONE|LOW|MEDIUM|HIGH|CRITICAL",
                message = "debe ser NONE, LOW, MEDIUM, HIGH o CRITICAL")
        String severity
) {
}
