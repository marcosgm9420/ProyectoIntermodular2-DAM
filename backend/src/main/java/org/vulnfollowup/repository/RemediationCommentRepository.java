package org.vulnfollowup.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.vulnfollowup.entity.RemediationComment;

import java.util.List;

public interface RemediationCommentRepository extends JpaRepository<RemediationComment, Long> {

    List<RemediationComment> findByVulnerabilityIdOrderByCreatedAtAsc(Long vulnerabilityId);
}
