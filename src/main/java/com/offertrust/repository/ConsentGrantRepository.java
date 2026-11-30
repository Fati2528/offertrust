package com.offertrust.repository;

import com.offertrust.domain.ConsentGrant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ConsentGrantRepository extends JpaRepository<ConsentGrant, UUID> {
    List<ConsentGrant> findByCandidateId(UUID candidateId);
    List<ConsentGrant> findBySubmissionId(UUID submissionId);

    @Query("""
        SELECT c FROM ConsentGrant c
        WHERE c.submission.id = :submissionId
          AND c.authorizedOrganization.id = :orgId
          AND c.revokedAt IS NULL
          AND c.expiresAt > :now
    """)
    Optional<ConsentGrant> findActiveGrant(
        @Param("submissionId") UUID submissionId,
        @Param("orgId") UUID orgId,
        @Param("now") Instant now
    );
}
