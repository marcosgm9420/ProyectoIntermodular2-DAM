package org.vulnfollowup.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.vulnfollowup.entity.ImportJob;

public interface ImportJobRepository extends JpaRepository<ImportJob, Long> {
}
