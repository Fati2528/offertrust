package com.offertrust.domain;

import com.offertrust.domain.enums.ReviewStage;
import com.offertrust.domain.enums.VerificationDecision;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "verification_records")
public class VerificationRecord {

    @Id
    private UUID id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "submission_id", nullable = false)
    private CandidateOfferSubmission submission;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "official_offer_id")
    private OfficialOffer officialOffer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewing_organization_id")
    private Organization reviewingOrganization;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reviewed_by_user_id", nullable = false)
    private User reviewedByUser;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "review_stage", nullable = false, length = 30)
    private ReviewStage reviewStage;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private VerificationDecision decision;

    @NotBlank
    @Column(name = "reason_and_notes", nullable = false, columnDefinition = "TEXT")
    private String reasonAndNotes;

    @Column(name = "sequence_number", insertable = false, updatable = false)
    private Long sequenceNumber;

    @NotNull
    @Column(name = "verified_at", nullable = false, updatable = false)
    private Instant verifiedAt = Instant.now();

    public VerificationRecord() {
        this.id = UUID.randomUUID();
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public CandidateOfferSubmission getSubmission() { return submission; }
    public void setSubmission(CandidateOfferSubmission submission) { this.submission = submission; }

    public OfficialOffer getOfficialOffer() { return officialOffer; }
    public void setOfficialOffer(OfficialOffer officialOffer) { this.officialOffer = officialOffer; }

    public Organization getReviewingOrganization() { return reviewingOrganization; }
    public void setReviewingOrganization(Organization reviewingOrganization) { this.reviewingOrganization = reviewingOrganization; }

    public User getReviewedByUser() { return reviewedByUser; }
    public void setReviewedByUser(User reviewedByUser) { this.reviewedByUser = reviewedByUser; }

    public ReviewStage getReviewStage() { return reviewStage; }
    public void setReviewStage(ReviewStage reviewStage) { this.reviewStage = reviewStage; }

    public VerificationDecision getDecision() { return decision; }
    public void setDecision(VerificationDecision decision) { this.decision = decision; }

    public String getReasonAndNotes() { return reasonAndNotes; }
    public void setReasonAndNotes(String reasonAndNotes) { this.reasonAndNotes = reasonAndNotes; }

    public Long getSequenceNumber() { return sequenceNumber; }

    public Instant getVerifiedAt() { return verifiedAt; }
    public void setVerifiedAt(Instant verifiedAt) { this.verifiedAt = verifiedAt; }
}
