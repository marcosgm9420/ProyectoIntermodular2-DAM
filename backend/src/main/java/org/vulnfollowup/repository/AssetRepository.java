package org.vulnfollowup.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.vulnfollowup.entity.Asset;

import java.util.Optional;

public interface AssetRepository extends JpaRepository<Asset, Long> {

    Optional<Asset> findByCode(String code);

    boolean existsByCode(String code);
}
