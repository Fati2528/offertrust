package com.offertrust.service;

import com.offertrust.domain.*;
import com.offertrust.domain.enums.*;
import com.offertrust.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class DomainAndVerificationServiceTests {

    @Autowired private OrganizationRepository orgRepo;
    @Autowired private UserRepository userRepo;
    @Autowired private OfficialOfferRepository officialOfferRepo;
    @Autowired private CandidateOfferSubmissionRepository submissionRepo;
    @Autowired private VerificationRecordRepository verificationRepo;
    @Autowired private ConsentGrantRepository consentRepo;
    @Autowired private VerificationService verificationService;
    @Autowired private ConsentService consentService;

    private Organization verifiedOrg;
    private Organization unverifiedOrg;
    private User hrUser;
    private User adminUser;
    private User candidateUser;
    private CandidateOfferSubmission submission;
    private OfficialOffer matchingOfficialOffer;

    @BeforeEach
    void setupTestData() {
        // 1. Organizations
        verifiedOrg = new Organization("Acme Corp", "REG-ACME-001", "acme.com");
        verifiedOrg.setVerificationStatus(OrgVerificationStatus.VERIFIED);
        verifiedOrg = orgRepo.save(verifiedOrg);

        unverifiedOrg = new Organization("Shadow Startup", "REG-SHADOW-002", "shadow.io");
        unverifiedOrg.setVerificationStatus(OrgVerificationStatus.UNVERIFIED);
        unverifiedOrg = orgRepo.save(unverifiedOrg);

        // 2. Users
        hrUser = new User("recruiter@acme.com", "hash", "Alice HR", UserRole.HR);
        hrUser.setOrganization(verifiedOrg);
        hrUser = userRepo.save(hrUser);

        adminUser = new User("admin@offertrust.com", "hash", "Bob Admin", UserRole.ADMIN);
        adminUser = userRepo.save(adminUser);

        candidateUser = new User("candidate@example.com", "hash", "Charlie Candidate", UserRole.CANDIDATE);
        candidateUser = userRepo.save(candidateUser);

        // 3. Candidate Submission
        submission = new CandidateOfferSubmission();
        submission.setCandidate(candidateUser);
        submission.setClaimedCompanyName("Acme Corp");
        submission.setClaimedJobTitle("Software Engineer");
        submission.setClaimedCompensation(new BigDecimal("95000.00"));
        submission.setDocumentStoragePath("uploads/fake-offer.pdf");
        submission.setDocumentSha256("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855");
        submission = submissionRepo.save(submission);

        // 4. Authentic Official Offer
        matchingOfficialOffer = new OfficialOffer();
        matchingOfficialOffer.setOrganization(verifiedOrg);
        matchingOfficialOffer.setIssuedByUser(hrUser);
        matchingOfficialOffer.setReferenceCode("OFF-2026-ACME-01");
        matchingOfficialOffer.setCandidateEmail("candidate@example.com");
        matchingOfficialOffer.setCandidateName("Charlie Candidate");
        matchingOfficialOffer.setJobTitle("Software Engineer");
        matchingOfficialOffer.setCompensationAmount(new BigDecimal("95000.00"));
        matchingOfficialOffer.setIssueDate(LocalDate.now());
        matchingOfficialOffer.setExpiryDate(LocalDate.now().plusMonths(1));
        matchingOfficialOffer = officialOfferRepo.save(matchingOfficialOffer);
    }

    @Test
    @DisplayName("HR can successfully verify a genuine submission matching an official offer")
    void testHrSuccessfulVerification() {
        VerificationRecord record = verificationService.recordReview(
                submission.getId(),
                hrUser,
                ReviewStage.INITIAL_REVIEW,
                VerificationDecision.CONFIRMED_GENUINE,
                "Verified against internal payroll system.",
                matchingOfficialOffer.getId()
        );

        assertNotNull(record.getId());
        assertEquals(VerificationDecision.CONFIRMED_GENUINE, record.getDecision());
        assertEquals(verifiedOrg.getId(), record.getReviewingOrganization().getId());

        // Verify status synchronized to VERIFIED_GENUINE
        CandidateOfferSubmission updated = submissionRepo.findById(submission.getId()).orElseThrow();
        assertEquals(SubmissionStatus.VERIFIED_GENUINE, updated.getLatestStatus());
        assertTrue(updated.getLatestVerificationSequence() > 0);
    }

    @Test
    @DisplayName("Deactivated user is strictly rejected from creating verification records")
    void testDeactivatedUserCannotVerify() {
        hrUser.setActive(false);
        userRepo.save(hrUser);

        assertThrows(IllegalStateException.class, () ->
            verificationService.recordReview(
                    submission.getId(),
                    hrUser,
                    ReviewStage.INITIAL_REVIEW,
                    VerificationDecision.CONFIRMED_GENUINE,
                    "Notes",
                    null
            )
        );
    }

    @Test
    @DisplayName("HR from unverified organization cannot issue verification decisions")
    void testUnverifiedOrgCannotVerify() {
        User savedUnverifiedHr = new User("unv@shadow.io", "hash", "Dan", UserRole.HR);
        savedUnverifiedHr.setOrganization(unverifiedOrg);
        savedUnverifiedHr = userRepo.save(savedUnverifiedHr);
        final User unverifiedHr = savedUnverifiedHr;  // effectively final for lambda

        assertThrows(IllegalStateException.class, () ->
            verificationService.recordReview(
                    submission.getId(),
                    unverifiedHr,
                    ReviewStage.INITIAL_REVIEW,
                    VerificationDecision.CONFIRMED_GENUINE,
                    "Notes",
                    null
            )
        );
    }

    @Test
    @DisplayName("Admin can conduct neutral appeal review with null reviewing organization")
    void testAdminAppealReviewNeutrality() {
        VerificationRecord appealRecord = verificationService.recordReview(
                submission.getId(),
                adminUser,
                ReviewStage.APPEAL_REVIEW,
                VerificationDecision.CONFIRMED_GENUINE,
                "Independent investigation validated authenticity.",
                matchingOfficialOffer.getId()
        );

        assertNotNull(appealRecord.getId());
        assertNull(appealRecord.getReviewingOrganization(), "Admin review must be neutral (null org)");
        assertEquals(ReviewStage.APPEAL_REVIEW, appealRecord.getReviewStage());

        CandidateOfferSubmission updated = submissionRepo.findById(submission.getId()).orElseThrow();
        assertEquals(SubmissionStatus.VERIFIED_GENUINE, updated.getLatestStatus());
    }

    @Test
    @DisplayName("Reject official offer linkage when recipient email does not match candidate")
    void testOfficialOfferCandidateMismatchRejected() {
        matchingOfficialOffer.setCandidateEmail("someone.else@example.com");
        OfficialOffer savedOffer = officialOfferRepo.save(matchingOfficialOffer);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
            verificationService.recordReview(
                    submission.getId(),
                    hrUser,
                    ReviewStage.INITIAL_REVIEW,
                    VerificationDecision.CONFIRMED_GENUINE,
                    "Notes",
                    savedOffer.getId()
            )
        );
        assertTrue(ex.getMessage().contains("does not match submitting candidate"));
    }

    @Test
    @DisplayName("Reject official offer linkage when organization does not match claimed company")
    void testOfficialOfferClaimedCompanyMismatchRejected() {
        submission.setClaimedCompanyName("Competitor Corp");
        submissionRepo.save(submission);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
            verificationService.recordReview(
                    submission.getId(),
                    adminUser,
                    ReviewStage.ADMIN_OVERRIDE,
                    VerificationDecision.CONFIRMED_GENUINE,
                    "Notes",
                    matchingOfficialOffer.getId()
            )
        );
        assertTrue(ex.getMessage().contains("does not match claimed company"));
    }

    @Test
    @DisplayName("Verification history is preserved across rechecks and appeals (append-only)")
    void testVerificationHistoryPreservation() {
        // Initial review: REJECTED
        verificationService.recordReview(
                submission.getId(),
                hrUser,
                ReviewStage.INITIAL_REVIEW,
                VerificationDecision.REJECTED_COUNTERFEIT,
                "Initial review failed.",
                null
        );

        CandidateOfferSubmission afterFirst = submissionRepo.findById(submission.getId()).orElseThrow();
        assertEquals(SubmissionStatus.REJECTED, afterFirst.getLatestStatus());

        // Appeal review: OVERTURNED to CONFIRMED_GENUINE
        verificationService.recordReview(
                submission.getId(),
                adminUser,
                ReviewStage.APPEAL_REVIEW,
                VerificationDecision.CONFIRMED_GENUINE,
                "Candidate submitted supplementary proof.",
                matchingOfficialOffer.getId()
        );

        CandidateOfferSubmission afterAppeal = submissionRepo.findById(submission.getId()).orElseThrow();
        assertEquals(SubmissionStatus.VERIFIED_GENUINE, afterAppeal.getLatestStatus());

        // Full history must contain both records
        List<VerificationRecord> history = verificationRepo.findBySubmissionIdOrderBySequenceNumberDesc(submission.getId());
        assertEquals(2, history.size(), "Both initial review and appeal must be preserved");
    }

    @Test
    @DisplayName("Consent revocation cuts off active access immediately")
    void testConsentRevocationLifecycle() {
        ConsentGrant grant = new ConsentGrant();
        grant.setCandidate(candidateUser);
        grant.setSubmission(submission);
        grant.setAuthorizedOrganization(verifiedOrg);
        grant.setScope(ConsentScope.FULL_COMPENSATION);
        grant.setPurpose("Verification for Senior role");
        grant.setExpiresAt(Instant.now().plus(30, ChronoUnit.DAYS));
        grant = consentRepo.save(grant);

        // Active check
        assertTrue(consentService.hasActiveConsent(submission.getId(), verifiedOrg.getId(), ConsentScope.FULL_COMPENSATION));

        // Revoke consent
        consentService.revokeConsent(grant.getId(), candidateUser.getId());

        // Access must now be immediately denied
        assertFalse(consentService.hasActiveConsent(submission.getId(), verifiedOrg.getId(), ConsentScope.FULL_COMPENSATION));
    }
}
