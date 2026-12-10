package org.vulnfollowup.dto;

import java.util.List;

/** Informe de un proveedor: sus datos y las vulnerabilidades pendientes de sus activos. */
public record ProviderReport(
        ProviderResponse provider,
        int pendingCount,
        List<VulnerabilityResponse> pendingVulnerabilities
) {
}
