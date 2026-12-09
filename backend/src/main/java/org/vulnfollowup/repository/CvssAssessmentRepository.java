package org.vulnfollowup.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.vulnfollowup.entity.CvssAssessment;

import java.util.List;
import java.util.Optional;

public interface CvssAssessmentRepository extends JpaRepository<CvssAssessment, Long> {

    Optional<CvssAssessment> findByVulnerabilityIdAndCurrentTrue(Long vulnerabilityId);

    List<CvssAssessment> findByVulnerabilityIdOrderByAssessedAtDesc(Long vulnerabilityId);
}
