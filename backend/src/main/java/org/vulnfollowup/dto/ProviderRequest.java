package org.vulnfollowup.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

/** Cuerpo de POST /api/providers (alta de un proveedor TIC). Solo ADMIN. */
public record ProviderRequest(
        @NotBlank @Pattern(regexp = "^PRV-[0-9]{3,}$", message = "debe tener el formato PRV-001")
        String code,
        @NotBlank @Size(max = 120)
        String name,
        @NotBlank @Size(max = 200)
        String serviceProvided,
        @NotBlank @Pattern(regexp = "LOW|MEDIUM|HIGH|CRITICAL", message = "debe ser LOW, MEDIUM, HIGH o CRITICAL")
        String criticality,
        @NotBlank @Size(max = 50)
        String contractRef,
        @NotNull
        LocalDate contractStart,
        // Opcional: sin fecha de fin = contrato indefinido
        LocalDate contractEnd,
        @NotNull
        LocalDate nextReviewDate,
        @NotBlank @Size(max = 100)
        String contactName,
        @NotBlank @Email
        String contactEmail,
        // Opcional: activos que dependen de este proveedor
        List<Long> assetIds
) {
}
