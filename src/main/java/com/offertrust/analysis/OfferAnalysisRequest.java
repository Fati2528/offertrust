package com.offertrust.analysis;

import com.offertrust.domain.CandidateOfferSubmission;
import com.offertrust.domain.OfficialOffer;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Payload representing the offer details submitted for rule-based risk evaluation.
 */
public record OfferAnalysisRequest(
        String companyName,
        String jobTitle,
        BigDecimal compensation,
        String currency,
        LocalDate offerDate,
        String candidateEmail,
        String recruiterEmail,
        String documentNotes,
        String officialOfferReferenceCode
) {
    public static OfferAnalysisRequest fromSubmission(CandidateOfferSubmission submission) {
        if (submission == null) {
            return new OfferAnalysisRequest(null, null, null, "USD", null, null, null, null, null);
        }
        return new OfferAnalysisRequest(
                submission.getClaimedCompanyName(),
                submission.getClaimedJobTitle(),
                submission.getClaimedCompensation(),
                submission.getCurrency() != null ? submission.getCurrency() : "USD",
                submission.getClaimedOfferDate(),
                submission.getCandidate() != null ? submission.getCandidate().getEmail() : null,
                null,
                null,
                null
        );
    }

    public static OfferAnalysisRequest fromSubmissionWithOfficialOffer(
            CandidateOfferSubmission submission,
            OfficialOffer officialOffer
    ) {
        if (submission == null) {
            return fromSubmission(null);
        }
        return new OfferAnalysisRequest(
                submission.getClaimedCompanyName(),
                submission.getClaimedJobTitle(),
                submission.getClaimedCompensation(),
                submission.getCurrency() != null ? submission.getCurrency() : "USD",
                submission.getClaimedOfferDate(),
                submission.getCandidate() != null ? submission.getCandidate().getEmail() : null,
                officialOffer != null && officialOffer.getIssuedByUser() != null
                        ? officialOffer.getIssuedByUser().getEmail()
                        : null,
                null,
                officialOffer != null ? officialOffer.getReferenceCode() : null
        );
    }
}
