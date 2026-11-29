package com.offertrust.analysis;

import com.offertrust.domain.CandidateOfferSubmission;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

/**
 * Rule-Based Offer Risk Analysis Service.
 *
 * Evaluates candidate-submitted job offers using deterministic, explainable verification rules:
 * 1. Recruiter email domain check (flags free webmail like Gmail/Yahoo instead of corporate domains).
 * 2. Financial payment / fee demand check (flags upfront training fees, wire transfers, crypto).
 * 3. Outlier compensation check (flags unrealistic salary figures for junior/entry-level positions).
 * 4. Urgency and pressure tactics check (flags high-pressure acceptance deadlines).
 * 5. Vital data completeness check (flags missing company names, titles, or abnormal dates).
 * 6. Recruiter domain mismatch check (flags mismatch between recruiter email domain and claimed company).
 *
 * Assigns an objective risk score from 0 to 100, classified as LOW, MEDIUM, or HIGH.
 * Requires NO external AI API or external network connectivity.
 */
@Service
public class RuleBasedOfferRiskAnalysisService {

    private static final Set<String> FREE_WEBMAIL_DOMAINS = Set.of(
            "gmail.com", "yahoo.com", "hotmail.com", "outlook.com",
            "aol.com", "mail.com", "proton.me", "protonmail.com",
            "icloud.com", "zoho.com", "yandex.com", "gmx.com"
    );

    private static final List<String> PAYMENT_KEYWORDS = List.of(
            "wire transfer", "western union", "moneygram", "cashier's check",
            "training fee", "application fee", "visa fee", "equipment fee",
            "deposit", "crypto", "bitcoin", "gift card", "processing fee",
            "send money", "upfront payment"
    );

    private static final List<String> URGENCY_KEYWORDS = List.of(
            "within 24 hours", "within 48 hours", "immediate start",
            "urgent action", "act immediately", "expire today",
            "respond immediately", "confidential deposit"
    );

    private static final List<String> ENTRY_LEVEL_TITLES = List.of(
            "intern", "junior", "entry", "assistant", "data entry",
            "typist", "receptionist", "clerk", "trainee"
    );

    /**
     * Analyzes a candidate submission directly.
     */
    public OfferRiskAnalysisResult analyzeSubmission(CandidateOfferSubmission submission) {
        if (submission == null) {
            return OfferRiskAnalysisResult.of(
                    50,
                    RiskLevel.MEDIUM,
                    List.of("No submission data provided for analysis."),
                    "Unable to evaluate: submission object is null.",
                    "Ensure valid offer submission data is submitted."
            );
        }
        return analyzeOffer(OfferAnalysisRequest.fromSubmission(submission));
    }

    /**
     * Analyzes recruitment offer details using rule-driven checks.
     */
    public OfferRiskAnalysisResult analyzeOffer(OfferAnalysisRequest request) {
        if (request == null) {
            return OfferRiskAnalysisResult.of(
                    50,
                    RiskLevel.MEDIUM,
                    List.of("Empty analysis request."),
                    "Evaluation could not be performed on an empty request.",
                    "Provide offer details for analysis."
            );
        }

        int totalScore = 0;
        List<String> indicators = new ArrayList<>();
        List<String> recommendations = new ArrayList<>();

        // -----------------------------------------------------------------
        // Rule 1: Recruiter Email Domain Check (+35 pts)
        // -----------------------------------------------------------------
        String recruiterEmail = request.recruiterEmail();
        if (recruiterEmail != null && !recruiterEmail.isBlank()) {
            String domain = extractDomain(recruiterEmail);
            if (domain != null && FREE_WEBMAIL_DOMAINS.contains(domain.toLowerCase())) {
                totalScore += 35;
                indicators.add("Recruiter contact uses a free/public webmail domain (" + domain + ") instead of a corporate email domain.");
                recommendations.add("Require recruiter to communicate from their verified corporate domain.");
            } else if (domain != null && request.companyName() != null && !request.companyName().isBlank()) {
                // Check if corporate domain relates to company name
                String companyClean = sanitizeForMatching(request.companyName());
                String domainClean = domain.split("\\.")[0].toLowerCase();
                if (companyClean.length() >= 4 && !domainClean.contains(companyClean) && !companyClean.contains(domainClean)) {
                    totalScore += 20;
                    indicators.add("Recruiter email domain (" + domain + ") does not appear to match the claimed company name (" + request.companyName() + ").");
                    recommendations.add("Verify whether the recruiter's domain is an authorized subsidiary or third-party agency.");
                }
            }
        }

        // -----------------------------------------------------------------
        // Rule 2: Upfront Payment / Fee Demand Check (+40 pts)
        // -----------------------------------------------------------------
        String notes = request.documentNotes();
        if (notes != null && !notes.isBlank()) {
            String lowerNotes = notes.toLowerCase();
            for (String keyword : PAYMENT_KEYWORDS) {
                if (lowerNotes.contains(keyword)) {
                    totalScore += 40;
                    indicators.add("Offer mentions upfront payment or financial transfer terms ('" + keyword + "').");
                    recommendations.add("Never send money, purchase gift cards, or pay upfront fees for employment.");
                    break;
                }
            }

            // -----------------------------------------------------------------
            // Rule 3: Urgency & High Pressure Tactics Check (+20 pts)
            // -----------------------------------------------------------------
            for (String urgency : URGENCY_KEYWORDS) {
                if (lowerNotes.contains(urgency)) {
                    totalScore += 20;
                    indicators.add("Offer document uses high-urgency pressure language ('" + urgency + "').");
                    recommendations.add("Take adequate time to review employment terms; do not rush under artificial deadlines.");
                    break;
                }
            }
        }

        // -----------------------------------------------------------------
        // Rule 4: Outlier Compensation Check (+30 or +15 pts)
        // -----------------------------------------------------------------
        BigDecimal compensation = request.compensation();
        String jobTitle = request.jobTitle();
        if (compensation != null) {
            if (compensation.compareTo(BigDecimal.ZERO) <= 0) {
                totalScore += 15;
                indicators.add("Compensation amount is zero or negative.");
                recommendations.add("Confirm that compensation terms are clearly stated.");
            } else if (jobTitle != null && !jobTitle.isBlank()) {
                String lowerTitle = jobTitle.toLowerCase();
                boolean isEntryLevel = ENTRY_LEVEL_TITLES.stream().anyMatch(lowerTitle::contains);
                // Flag if entry level role claims > $140,000 / year
                if (isEntryLevel && compensation.compareTo(new BigDecimal("140000")) > 0) {
                    totalScore += 30;
                    indicators.add("Stated compensation ($" + compensation.toPlainString() + ") is disproportionately high for a junior/entry-level role ('" + jobTitle + "').");
                    recommendations.add("Cross-reference compensation against standard industry benchmark data.");
                }
            }
        }

        // -----------------------------------------------------------------
        // Rule 5: Critical Information Completeness Check (+15 to +25 pts)
        // -----------------------------------------------------------------
        if (request.companyName() == null || request.companyName().trim().length() < 2) {
            totalScore += 25;
            indicators.add("Claimed company name is missing or too short to be verified.");
            recommendations.add("Obtain full corporate legal entity name.");
        }

        if (request.jobTitle() == null || request.jobTitle().trim().isEmpty()) {
            totalScore += 15;
            indicators.add("Job title is unspecified or blank.");
            recommendations.add("Request explicit job title and position description.");
        }

        LocalDate offerDate = request.offerDate();
        if (offerDate == null) {
            totalScore += 10;
            indicators.add("Offer issue date is not specified.");
        } else {
            LocalDate now = LocalDate.now();
            if (offerDate.isAfter(now.plusMonths(6))) {
                totalScore += 15;
                indicators.add("Offer issue date is unusually far in the future (" + offerDate + ").");
            } else if (offerDate.isBefore(now.minusYears(1))) {
                totalScore += 15;
                indicators.add("Offer issue date is over one year in the past (" + offerDate + ").");
            }
        }

        // Bound score strictly between 0 and 100
        int finalScore = Math.max(0, Math.min(100, totalScore));
        RiskLevel level = OfferRiskAnalysisResult.deriveRiskLevel(finalScore);

        // Build human-friendly explanation based on risk classification
        String explanation = switch (level) {
            case LOW -> indicators.isEmpty()
                    ? "All evaluated offer parameters align with normal recruitment practices. No suspicious indicators detected."
                    : "Low risk detected. Minor observations noted: " + String.join("; ", indicators);
            case MEDIUM -> "Moderate risk detected with " + indicators.size() + " warning signal(s). Review recommended: " + String.join("; ", indicators);
            case HIGH -> "Elevated risk detected with " + indicators.size() + " significant warning signal(s). Scrutiny required: " + String.join("; ", indicators);
        };

        if (recommendations.isEmpty()) {
            recommendations.add("Proceed with standard verification against official employer records.");
        }

        String finalRecommendation = String.join(" ", recommendations);

        return OfferRiskAnalysisResult.of(
                finalScore,
                level,
                indicators,
                explanation,
                finalRecommendation
        );
    }

    private String extractDomain(String email) {
        if (email == null || !email.contains("@")) return null;
        String[] parts = email.trim().split("@");
        return parts.length > 1 ? parts[1].trim().toLowerCase() : null;
    }

    private String sanitizeForMatching(String input) {
        if (input == null) return "";
        return input.toLowerCase()
                .replaceAll("\\b(inc|corp|corporation|llc|ltd|limited|technologies|tech|solutions)\\b", "")
                .replaceAll("[^a-z0-9]", "")
                .trim();
    }
}
