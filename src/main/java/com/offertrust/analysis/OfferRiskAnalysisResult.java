package com.offertrust.analysis;

import java.time.Instant;
import java.util.Collections;
import java.util.List;

/**
 * Structured result of the Rule-Based Offer Risk Analysis.
 *
 * Keeps the existing risk result structure:
 * - riskScore (0 to 100)
 * - riskLevel (LOW, MEDIUM, HIGH)
 * - suspiciousIndicators (List of flagged indicators)
 * - explanation (Summary reasoning from triggered rules)
 * - recommendation (Actionable guidance for reviewers)
 * - analysisType ("Rule-Based Offer Risk Analysis")
 * - evaluatedAt (Timestamp)
 */
public record OfferRiskAnalysisResult(
        int riskScore,
        RiskLevel riskLevel,
        List<String> suspiciousIndicators,
        String explanation,
        String recommendation,
        String analysisType,
        Instant evaluatedAt
) {
    public static final String DEFAULT_ANALYSIS_TYPE = "Rule-Based Offer Risk Analysis";

    public static OfferRiskAnalysisResult of(
            int riskScore,
            RiskLevel riskLevel,
            List<String> suspiciousIndicators,
            String explanation,
            String recommendation
    ) {
        int boundedScore = Math.max(0, Math.min(100, riskScore));
        RiskLevel level = riskLevel != null ? riskLevel : deriveRiskLevel(boundedScore);

        return new OfferRiskAnalysisResult(
                boundedScore,
                level,
                suspiciousIndicators != null ? List.copyOf(suspiciousIndicators) : Collections.emptyList(),
                explanation != null ? explanation : "Evaluation completed.",
                recommendation != null ? recommendation : "Verify details with issuing organization.",
                DEFAULT_ANALYSIS_TYPE,
                Instant.now()
        );
    }

    public static RiskLevel deriveRiskLevel(int score) {
        if (score < 30) {
            return RiskLevel.LOW;
        } else if (score < 70) {
            return RiskLevel.MEDIUM;
        } else {
            return RiskLevel.HIGH;
        }
    }
}
