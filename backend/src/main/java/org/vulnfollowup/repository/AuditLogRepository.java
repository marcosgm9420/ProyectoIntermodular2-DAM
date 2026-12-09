package org.vulnfollowup.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.vulnfollowup.entity.AuditLog;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
}
