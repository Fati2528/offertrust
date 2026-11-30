package com.offertrust.repository;

import com.offertrust.domain.CandidateOfferSubmission;
import com.offertrust.domain.enums.SubmissionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface CandidateOfferSubmissionRepository extends JpaRepository<CandidateOfferSubmission, UUID> {
    List<CandidateOfferSubmission> findByCandidateId(UUID candidateId);
    List<CandidateOfferSubmission> findByDocumentSha256(String documentSha256);
    List<CandidateOfferSubmission> findByLatestStatus(SubmissionStatus latestStatus);
}
