package com.offertrust.analysis;

import com.offertrust.domain.CandidateOfferSubmission;
import com.offertrust.domain.User;
import com.offertrust.domain.enums.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for Rule-Based Offer Risk Analysis.
 *
 * Verifies that:
 * 1. Clean, standard offers produce a LOW risk score (< 30).
 * 2. Free webmail recruiter email triggers suspicious indicator and MEDIUM risk.
 * 3. Upfront fee demands trigger severe indicator and elevate risk to HIGH.
 * 4. Disproportionate entry-level compensation is detected.
 * 5. High-pressure / urgency tactics are flagged.
 * 6. Missing critical details add points.
 * 7. Scores are strictly bounded between 0 and 100.
 * 8. All results are clearly labeled as "Rule-Based Offer Risk Analysis".
 * 9. No external AI dependencies or API keys are required.
 */
class RuleBasedOfferRiskAnalysisServiceTests {

    private RuleBasedOfferRiskAnalysisService service;

    @BeforeEach
    void setup() {
        service = new RuleBasedOfferRiskAnalysisService();
    }

    @Test
    @DisplayName("Clean, legitimate offer details produce LOW risk score and zero suspicious indicators")
    void testCleanLegitimateOfferHasLowRisk() {
        OfferAnalysisRequest request = new OfferAnalysisRequest(
                "Acme Corp",
                "Senior Software Engineer",
                new BigDecimal("120000.00"),
                "USD",
                LocalDate.now(),
                "charlie.candidate@example.com",
                "recruiter@acme.com",
                "Standard offer package with 401k match and health benefits.",
                "OFF-2026-ACME-01"
        );

        OfferRiskAnalysisResult result = service.analyzeOffer(request);

        assertNotNull(result);
        assertEquals(RiskLevel.LOW, result.riskLevel());
        assertEquals(0, result.riskScore(), "Clean offer should receive 0 risk score");
        assertTrue(result.suspiciousIndicators().isEmpty(), "No indicators should be flagged");
        assertEquals("Rule-Based Offer Risk Analysis", result.analysisType());
        assertTrue(result.explanation().contains("align with normal recruitment practices"));
    }

    @Test
    @DisplayName("Recruiter using public free webmail (e.g. Gmail) triggers MEDIUM risk and indicator")
    void testPublicWebmailRecruiterTriggersMediumRisk() {
        OfferAnalysisRequest request = new OfferAnalysisRequest(
                "Acme Corp",
                "Software Engineer",
                new BigDecimal("95000.00"),
                "USD",
                LocalDate.now(),
                "candidate@example.com",
                "recruiter123@gmail.com", // Free webmail!
                null,
                null
        );

        OfferRiskAnalysisResult result = service.analyzeOffer(request);

        assertNotNull(result);
        assertEquals(RiskLevel.MEDIUM, result.riskLevel());
        assertTrue(result.riskScore() >= 30, "Should exceed medium risk threshold");
        assertTrue(result.suspiciousIndicators().stream()
                .anyMatch(i -> i.contains("free/public webmail domain")));
        assertTrue(result.recommendation().contains("verified corporate domain"));
    }

    @Test
    @DisplayName("Upfront payment / fee demand combined with free webmail triggers HIGH risk")
    void testUpfrontPaymentDemandTriggersHighRisk() {
        OfferAnalysisRequest request = new OfferAnalysisRequest(
                "Global Logistics LLC",
                "Administrative Assistant",
                new BigDecimal("60000.00"),
                "USD",
                LocalDate.now(),
                "applicant@example.com",
                "recruiter@yahoo.com", // +35 pts
                "Applicant must send a training fee deposit via wire transfer before laptop is dispatched.", // +40 pts
                null
        );

        OfferRiskAnalysisResult result = service.analyzeOffer(request);

        assertNotNull(result);
        assertEquals(RiskLevel.HIGH, result.riskLevel());
        assertTrue(result.riskScore() >= 70, "Should exceed high risk threshold (35 + 40 = 75)");
        assertTrue(result.suspiciousIndicators().stream()
                .anyMatch(i -> i.contains("upfront payment") || i.contains("wire transfer")));
        assertTrue(result.recommendation().contains("Never send money"));
    }

    @Test
    @DisplayName("Disproportionately high compensation for entry-level role is flagged")
    void testUnrealisticEntryLevelCompensationTriggersRisk() {
        OfferAnalysisRequest request = new OfferAnalysisRequest(
                "Tech Data Inc",
                "Junior Data Entry Clerk", // Entry level title
                new BigDecimal("185000.00"), // Unrealistic $185k
                "USD",
                LocalDate.now(),
                "cand@example.com",
                "hr@techdata.com",
                "Immediate position.",
                null
        );

        OfferRiskAnalysisResult result = service.analyzeOffer(request);

        assertNotNull(result);
        assertTrue(result.suspiciousIndicators().stream()
                .anyMatch(i -> i.contains("disproportionately high for a junior/entry-level role")));
        assertTrue(result.riskScore() >= 30);
    }

    @Test
    @DisplayName("High pressure urgency keywords trigger suspicious indicator")
    void testUrgencyPressureTacticsTriggerRisk() {
        OfferAnalysisRequest request = new OfferAnalysisRequest(
                "Acme Corp",
                "Product Manager",
                new BigDecimal("110000.00"),
                "USD",
                LocalDate.now(),
                "cand@example.com",
                "hr@acme.com",
                "Offer expires within 24 hours. Candidate must act immediately to secure position.",
                null
        );

        OfferRiskAnalysisResult result = service.analyzeOffer(request);

        assertNotNull(result);
        assertTrue(result.suspiciousIndicators().stream()
                .anyMatch(i -> i.contains("high-urgency pressure language")));
    }

    @Test
    @DisplayName("Missing critical details (company name, title, date) add risk points")
    void testMissingCriticalOfferDetailsTriggersRisk() {
        OfferAnalysisRequest request = new OfferAnalysisRequest(
                "", // Missing company
                "", // Missing title
                null,
                "USD",
                null, // Missing date
                "cand@example.com",
                null,
                null,
                null
        );

        OfferRiskAnalysisResult result = service.analyzeOffer(request);

        assertNotNull(result);
        assertTrue(result.riskScore() >= 50);
        assertTrue(result.suspiciousIndicators().stream()
                .anyMatch(i -> i.toLowerCase().contains("company name is missing")));
        assertTrue(result.suspiciousIndicators().stream()
                .anyMatch(i -> i.toLowerCase().contains("job title is unspecified")));
        assertTrue(result.suspiciousIndicators().stream()
                .anyMatch(i -> i.toLowerCase().contains("offer issue date is not specified")));
    }

    @Test
    @DisplayName("Recruiter domain mismatch with claimed company triggers warning")
    void testRecruiterDomainMismatchWithCompany() {
        OfferAnalysisRequest request = new OfferAnalysisRequest(
                "Google Inc",
                "Software Engineer",
                new BigDecimal("130000.00"),
                "USD",
                LocalDate.now(),
                "cand@example.com",
                "recruiter@completelyunrelateddomain.org",
                null,
                null
        );

        OfferRiskAnalysisResult result = service.analyzeOffer(request);

        assertNotNull(result);
        assertTrue(result.suspiciousIndicators().stream()
                .anyMatch(i -> i.contains("does not appear to match")));
    }

    @Test
    @DisplayName("CandidateOfferSubmission entity can be analyzed directly")
    void testAnalyzeSubmissionDirectly() {
        User candidate = new User("cand@example.com", "hash", "Charlie", UserRole.CANDIDATE);
        CandidateOfferSubmission submission = new CandidateOfferSubmission();
        submission.setCandidate(candidate);
        submission.setClaimedCompanyName("Acme Corp");
        submission.setClaimedJobTitle("Systems Engineer");
        submission.setClaimedCompensation(new BigDecimal("105000.00"));
        submission.setClaimedOfferDate(LocalDate.now());
        submission.setDocumentStoragePath("uploads/test.pdf");
        submission.setDocumentSha256("hash123");

        OfferRiskAnalysisResult result = service.analyzeSubmission(submission);

        assertNotNull(result);
        assertEquals(RiskLevel.LOW, result.riskLevel());
        assertEquals("Rule-Based Offer Risk Analysis", result.analysisType());
    }

    @Test
    @DisplayName("Null request and null submission are handled gracefully without exceptions")
    void testNullInputsHandledGracefully() {
        OfferRiskAnalysisResult fromNullReq = service.analyzeOffer(null);
        assertNotNull(fromNullReq);
        assertEquals(RiskLevel.MEDIUM, fromNullReq.riskLevel());

        OfferRiskAnalysisResult fromNullSub = service.analyzeSubmission(null);
        assertNotNull(fromNullSub);
        assertEquals(RiskLevel.MEDIUM, fromNullSub.riskLevel());
    }

    @Test
    @DisplayName("Risk score is capped at 100 even when multiple rules trigger")
    void testRiskScoreBoundedBetweenZeroAndHundred() {
        // Triggers webmail (35), payment (40), urgency (20), missing title (15), missing company (25) -> sum > 100
        OfferAnalysisRequest request = new OfferAnalysisRequest(
                "",
                "",
                null,
                "USD",
                null,
                "cand@example.com",
                "fraudster@gmail.com",
                "Send crypto deposit via wire transfer within 24 hours.",
                null
        );

        OfferRiskAnalysisResult result = service.analyzeOffer(request);

        assertNotNull(result);
        assertEquals(100, result.riskScore(), "Risk score must be capped at 100");
        assertEquals(RiskLevel.HIGH, result.riskLevel());
    }

    @Test
    @DisplayName("Risk level classification thresholds operate correctly")
    void testClassificationThresholds() {
        assertEquals(RiskLevel.LOW, OfferRiskAnalysisResult.deriveRiskLevel(0));
        assertEquals(RiskLevel.LOW, OfferRiskAnalysisResult.deriveRiskLevel(29));
        assertEquals(RiskLevel.MEDIUM, OfferRiskAnalysisResult.deriveRiskLevel(30));
        assertEquals(RiskLevel.MEDIUM, OfferRiskAnalysisResult.deriveRiskLevel(69));
        assertEquals(RiskLevel.HIGH, OfferRiskAnalysisResult.deriveRiskLevel(70));
        assertEquals(RiskLevel.HIGH, OfferRiskAnalysisResult.deriveRiskLevel(100));
    }
}
