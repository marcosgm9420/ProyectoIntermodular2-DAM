package org.vulnfollowup.dto;

public record AssetResponse(
        Long id,
        String code,
        String name,
        String type,
        Long ownerId,
        String ownerUsername,
        String environment,
        String status
) {
}
