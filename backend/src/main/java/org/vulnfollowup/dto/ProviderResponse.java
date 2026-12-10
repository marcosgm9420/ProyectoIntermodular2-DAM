package org.vulnfollowup.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Proveedor TIC con sus activos y si esta "en riesgo":
 * critico con vulnerabilidades criticas sin resolver, o con la revision vencida.
 */
public record ProviderResponse(
        Long id,
        String code,
        String name,
        String serviceProvided,
        String criticality,
        String contractRef,
        LocalDate contractStart,
        LocalDate contractEnd,
        LocalDate nextReviewDate,
        String contactName,
        String contactEmail,
        List<Long> assetIds,
        boolean atRisk,
        List<String> riskReasons
) {
}
