package com.offertrust.repository;

import com.offertrust.domain.VerificationRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface VerificationRecordRepository extends JpaRepository<VerificationRecord, UUID> {
    List<VerificationRecord> findBySubmissionIdOrderBySequenceNumberDesc(UUID submissionId);
    
    @Query("SELECT v FROM VerificationRecord v WHERE v.submission.id = :submissionId ORDER BY v.sequenceNumber DESC LIMIT 1")
    Optional<VerificationRecord> findLatestBySubmissionId(@Param("submissionId") UUID submissionId);

    List<VerificationRecord> findByReviewingOrganizationId(UUID organizationId);
}
