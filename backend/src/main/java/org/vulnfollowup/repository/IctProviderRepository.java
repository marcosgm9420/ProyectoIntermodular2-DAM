package org.vulnfollowup.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.vulnfollowup.entity.IctProvider;

import java.util.Optional;

public interface IctProviderRepository extends JpaRepository<IctProvider, Long> {

    Optional<IctProvider> findByCode(String code);

    boolean existsByName(String name);
}
