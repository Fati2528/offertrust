package com.offertrust.service;

import com.offertrust.domain.*;
import com.offertrust.domain.enums.*;
import com.offertrust.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.UUID;

/**
 * Service enforcing reviewer authorization, stage neutrality,
 * official offer matching consistency, and atomic status sync.
 */
@Service
@Transactional
public class VerificationService {

    private final VerificationRecordRepository verificationRecordRepository;
    private final CandidateOfferSubmissionRepository submissionRepository;
    private final OfficialOfferRepository officialOfferRepository;

    public VerificationService(
            VerificationRecordRepository verificationRecordRepository,
            CandidateOfferSubmissionRepository submissionRepository,
            OfficialOfferRepository officialOfferRepository) {
        this.verificationRecordRepository = verificationRecordRepository;
        this.submissionRepository = submissionRepository;
        this.officialOfferRepository = officialOfferRepository;
    }

    /**
     * Conducts a verification review with strict domain and authorization validation.
     */
    public VerificationRecord recordReview(
            UUID submissionId,
            User reviewer,
            ReviewStage stage,
            VerificationDecision decision,
            String notes,
            UUID officialOfferId) {

        // 1. Validate Reviewer is Active
        if (!reviewer.isActive()) {
            throw new IllegalStateException("Reviewer account is deactivated.");
        }

        // 2. Load Submission
        CandidateOfferSubmission submission = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new IllegalArgumentException("Candidate submission not found: " + submissionId));

        // 3. Stage & Role Rules
        Organization reviewingOrg = null;
        if (stage == ReviewStage.ADMIN_OVERRIDE || stage == ReviewStage.APPEAL_REVIEW) {
            if (reviewer.getRole() != UserRole.ADMIN) {
                throw new SecurityException("Only Platform Admins may conduct " + stage);
            }
            // Admin reviews are neutral: reviewing organization is explicitly null
        } else {
            // HR Stages (INITIAL_REVIEW, RECHECK)
            if (reviewer.getRole() != UserRole.HR) {
                throw new SecurityException("Only HR professionals may conduct " + stage);
            }
            if (reviewer.getOrganization() == null || 
                reviewer.getOrganization().getVerificationStatus() != OrgVerificationStatus.VERIFIED) {
                throw new IllegalStateException("HR reviewer must belong to a verified organization.");
            }
            reviewingOrg = reviewer.getOrganization();
        }

        // 4. Official Offer Validation (Applies to BOTH HR and Admin reviews if linked)
        OfficialOffer linkedOffer = null;
        if (officialOfferId != null) {
            linkedOffer = officialOfferRepository.findById(officialOfferId)
                    .orElseThrow(() -> new IllegalArgumentException("Official offer not found: " + officialOfferId));

            // HR check: offer must belong to HR's organization
            if (reviewingOrg != null && !linkedOffer.getOrganization().getId().equals(reviewingOrg.getId())) {
                throw new SecurityException("Official offer does not belong to the reviewing organization.");
            }

            // Candidate match: official offer recipient must match submitting candidate email
            String candidateEmail = submission.getCandidate().getEmail();
            if (!linkedOffer.getCandidateEmail().equalsIgnoreCase(candidateEmail)) {
                throw new IllegalArgumentException(
                    "Official offer recipient (" + linkedOffer.getCandidateEmail() + 
                    ") does not match submitting candidate (" + candidateEmail + ")."
                );
            }

            // Claimed company match: official offer organization name must match claimed company
            String offerOrgName = linkedOffer.getOrganization().getName().trim();
            String claimedCompany = submission.getClaimedCompanyName().trim();
            if (!offerOrgName.equalsIgnoreCase(claimedCompany)) {
                throw new IllegalArgumentException(
                    "Official offer organization (" + offerOrgName + 
                    ") does not match claimed company (" + claimedCompany + ")."
                );
            }
        }

        // 5. Construct and Save Append-Only Record
        VerificationRecord record = new VerificationRecord();
        record.setSubmission(submission);
        record.setOfficialOffer(linkedOffer);
        record.setReviewingOrganization(reviewingOrg);
        record.setReviewedByUser(reviewer);
        record.setReviewStage(stage);
        record.setDecision(decision);
        record.setReasonAndNotes(notes);

        VerificationRecord saved = verificationRecordRepository.save(record);

        // 6. Concurrency-Safe Application-Level Status Sync
        long newSeq = saved.getSequenceNumber() != null ? saved.getSequenceNumber() : 
                      submission.getLatestVerificationSequence() + 1;
        
        if (newSeq > submission.getLatestVerificationSequence()) {
            SubmissionStatus newStatus = switch (decision) {
                case CONFIRMED_GENUINE -> SubmissionStatus.VERIFIED_GENUINE;
                case REJECTED_COUNTERFEIT, REJECTED_ALTERED -> SubmissionStatus.REJECTED;
                case INCONCLUSIVE -> SubmissionStatus.INCONCLUSIVE;
            };
            submission.setLatestStatus(newStatus);
            submission.setLatestVerificationSequence(newSeq);
            submissionRepository.save(submission);
        }

        return saved;
    }
}
