package org.vulnfollowup.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.vulnfollowup.dto.AssetRequest;
import org.vulnfollowup.dto.AssetResponse;
import org.vulnfollowup.entity.AppUser;
import org.vulnfollowup.entity.Asset;
import org.vulnfollowup.entity.AssetType;
import org.vulnfollowup.entity.Environment;
import org.vulnfollowup.exception.ConflictException;
import org.vulnfollowup.exception.NotFoundException;
import org.vulnfollowup.repository.AppUserRepository;
import org.vulnfollowup.repository.AssetRepository;

import java.util.Comparator;
import java.util.List;

@Service
public class AssetService {

    private final AssetRepository assetRepository;
    private final AppUserRepository userRepository;

    public AssetService(AssetRepository assetRepository, AppUserRepository userRepository) {
        this.assetRepository = assetRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<AssetResponse> findAll() {
        return assetRepository.findAll().stream()
                .sorted(Comparator.comparing(Asset::getCode))
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public AssetResponse findById(Long id) {
        return toResponse(assetRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("No existe el activo " + id)));
    }

    @Transactional
    public AssetResponse create(AssetRequest request) {
        if (assetRepository.existsByCode(request.code())) {
            throw new ConflictException("Ya existe un activo con el codigo " + request.code());
        }
        AppUser owner = userRepository.findById(request.ownerId())
                .orElseThrow(() -> new IllegalArgumentException("No existe el usuario responsable " + request.ownerId()));

        Asset asset = new Asset();
        asset.setCode(request.code());
        asset.setName(request.name());
        asset.setType(AssetType.valueOf(request.type()));
        asset.setOwner(owner);
        asset.setEnvironment(Environment.valueOf(request.environment()));
        return toResponse(assetRepository.save(asset));
    }

    private AssetResponse toResponse(Asset a) {
        return new AssetResponse(a.getId(), a.getCode(), a.getName(), a.getType().name(),
                a.getOwner().getId(), a.getOwner().getUsername(),
                a.getEnvironment().name(), a.getStatus().name());
    }
}
